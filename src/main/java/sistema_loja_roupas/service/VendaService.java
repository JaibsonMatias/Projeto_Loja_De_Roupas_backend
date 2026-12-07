
package sistema_loja_roupas.service;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.data.jpa.domain.Specification;
import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import sistema_loja_roupas.dto.RelatorioVendasResumoDTO;
import java.math.BigDecimal;
import java.math.RoundingMode;
import sistema_loja_roupas.dto.ItemVendaRequest;
import sistema_loja_roupas.dto.VendaRequest;
import sistema_loja_roupas.entity.Cliente;
import sistema_loja_roupas.entity.ItemVenda;
import sistema_loja_roupas.entity.Produto;
import sistema_loja_roupas.entity.Venda;
import sistema_loja_roupas.repository.ClienteRepository;
import sistema_loja_roupas.repository.ItemVendaRepository;
import sistema_loja_roupas.repository.ProdutoRepository;
import sistema_loja_roupas.repository.VendaRepository;
import sistema_loja_roupas.dto.ProdutoMaisVendidoDTO;
import java.time.LocalDateTime;
import java.util.List;
import sistema_loja_roupas.dto.ItemVendaResponse;
import java.util.stream.Collectors;
import sistema_loja_roupas.dto.CategoriaMaisVendidaDTO;
import sistema_loja_roupas.dto.RelatorioGerencialDTO;
import sistema_loja_roupas.dto.FaturamentoDiarioDTO;
import java.time.LocalDate;
import sistema_loja_roupas.entity.MovimentacaoEstoque;
import sistema_loja_roupas.entity.TipoMovimentacao;
import sistema_loja_roupas.repository.MovimentacaoEstoqueRepository;



@Service
public class VendaService {

    private final ClienteRepository clienteRepository;
    private final ProdutoRepository produtoRepository;
    private final VendaRepository vendaRepository;
    private final ItemVendaRepository itemVendaRepository;
    private final MovimentacaoEstoqueRepository movimentacaoEstoqueRepository;

    public VendaService(
            ClienteRepository clienteRepository,
            ProdutoRepository produtoRepository,
            VendaRepository vendaRepository,
            ItemVendaRepository itemVendaRepository,
            MovimentacaoEstoqueRepository movimentacaoEstoqueRepository) {

        this.clienteRepository = clienteRepository;
        this.produtoRepository = produtoRepository;
        this.vendaRepository = vendaRepository;
        this.itemVendaRepository = itemVendaRepository;
        this.movimentacaoEstoqueRepository = movimentacaoEstoqueRepository;
    }

    @Transactional
    public Venda criarVenda(VendaRequest request) {

        // 1. Verificar se o cliente existe
        Cliente cliente = clienteRepository.findById(request.getClienteId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Cliente não encontrado"
                ));

        // 2. Preparar a venda
        Venda venda = new Venda();
        venda.setCliente(cliente);
        venda.setDataVenda(LocalDateTime.now());
        venda.setStatus("FINALIZADA");

        BigDecimal total = BigDecimal.ZERO;
        List<ItemVenda> itensVenda = new ArrayList<>();
        List<MovimentacaoEstoque> movimentacoes = new ArrayList<>();

        // Bloquear produtos em ordem crescente para reduzir deadlocks em vendas simultâneas.
        List<Long> produtoIdsOrdenados = request.getItens().stream()
                .map(ItemVendaRequest::getProdutoId)
                .distinct()
                .sorted()
                .toList();
        produtoRepository.buscarPorIdsComBloqueioOrdenados(produtoIdsOrdenados);

        // 3. Validar produtos e calcular valores
        for (ItemVendaRequest itemRequest : request.getItens()) {

            Produto produto = produtoRepository
                    .buscarPorIdComBloqueio(itemRequest.getProdutoId())
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND,
                            "Produto não encontrado: "
                                    + itemRequest.getProdutoId()
                    ));
            if (!Boolean.TRUE.equals(produto.getAtivo())) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Não é possível realizar a venda. O produto está inativo: "
                                + produto.getNome()
                );
            }

            Integer quantidade = itemRequest.getQuantidade();

            if (quantidade == null || quantidade <= 0) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "A quantidade deve ser maior que zero"
                );
            }

            if (produto.getQuantidadeEstoque() == null
                    || produto.getQuantidadeEstoque() < quantidade) {

                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Estoque insuficiente para o produto: "
                                + produto.getNome()
                );
            }

            if (produto.getPreco() == null
                    || produto.getPreco().compareTo(BigDecimal.ZERO) < 0) {

                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "O produto possui um preço inválido: "
                                + produto.getNome()
                );
            }

            // Registrar o preço praticado nesta venda
            ItemVenda itemVenda = new ItemVenda();
            itemVenda.setVenda(venda);
            itemVenda.setProduto(produto);
            itemVenda.setQuantidade(quantidade);
            itemVenda.setPrecoUnitario(produto.getPreco());

            // Calcular subtotal
            BigDecimal subtotal = produto.getPreco()
                    .multiply(BigDecimal.valueOf(quantidade));

            total = total.add(subtotal);
            if (total.compareTo(new BigDecimal("99999999.99")) > 0) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "O total da venda excede o limite máximo permitido"
                );
            }

            // Registrar o estoque antes da baixa
            int estoqueAnterior = produto.getQuantidadeEstoque();

            // Dar baixa no estoque
            produto.setQuantidadeEstoque(
                    estoqueAnterior - quantidade
            );

            int estoquePosterior = produto.getQuantidadeEstoque();

            produtoRepository.save(produto);
            itensVenda.add(itemVenda);

            // Preparar o registro da movimentação automática
            MovimentacaoEstoque movimentacao = new MovimentacaoEstoque();

            movimentacao.setProduto(produto);
            movimentacao.setTipo(TipoMovimentacao.VENDA);
            movimentacao.setQuantidade(quantidade);
            movimentacao.setEstoqueAnterior(estoqueAnterior);
            movimentacao.setEstoquePosterior(estoquePosterior);
            movimentacao.setDataMovimentacao(LocalDateTime.now());
            movimentacao.setMotivo("Baixa automática pela venda");
            movimentacao.setResponsavel("Sistema");

            movimentacoes.add(movimentacao);
        }

        // 4. Registrar o total calculado
        venda.setTotal(total);

        // 5. Salvar a venda
        Venda vendaSalva = vendaRepository.save(venda);

        // 6. Salvar os itens vinculados à venda
        for (ItemVenda item : itensVenda) {
            item.setVenda(vendaSalva);
        }

        itemVendaRepository.saveAll(itensVenda);

        // Vincular e salvar as movimentações à venda já cadastrada
        for (MovimentacaoEstoque movimentacao : movimentacoes) {
            movimentacao.setVenda(vendaSalva);
        }

        movimentacaoEstoqueRepository.saveAll(movimentacoes);

        return vendaSalva;

    }

    @Transactional(readOnly = true)
    public List<Venda> listarVendas() {
        return vendaRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Page<Venda> listarVendasPaginadas(int pagina, int tamanho) {
        if (pagina < 0) {
            throw new IllegalArgumentException("A página não pode ser negativa.");
        }
        if (tamanho < 1 || tamanho > 100) {
            throw new IllegalArgumentException("O tamanho da página deve estar entre 1 e 100.");
        }
        return vendaRepository.findAll(PageRequest.of(
                pagina,
                tamanho,
                Sort.by(Sort.Direction.DESC, "dataVenda").and(Sort.by(Sort.Direction.DESC, "id"))
        ));
    }

    @Transactional(readOnly = true)
    public Venda buscarVendaPorId(Long id) {
        return vendaRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Venda não encontrada com ID: " + id
                ));
    }


    @Transactional(readOnly = true)
    public List<ItemVendaResponse> buscarItensPorVenda(Long vendaId) {

        vendaRepository.findById(vendaId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Venda não encontrada com ID: " + vendaId
                ));

        return itemVendaRepository.findByVendaId(vendaId)
                .stream()
                .map(item -> {
                    ItemVendaResponse response = new ItemVendaResponse();

                    response.setId(item.getId());
                    response.setProdutoId(item.getProduto().getId());
                    response.setNomeProduto(item.getProduto().getNome());
                    response.setQuantidade(item.getQuantidade());
                    response.setPrecoUnitario(item.getPrecoUnitario());
                    response.setSubtotal(item.getSubtotal());

                    return response;
                })
                .collect(Collectors.toList());
    }

    @Transactional
    public Venda cancelarVenda(Long vendaId) {

        // 1. Buscar a venda
        Venda venda = vendaRepository.buscarPorIdComBloqueio(vendaId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Venda não encontrada com ID: " + vendaId
                ));

        // 2. Impedir o cancelamento duplicado
        if ("CANCELADA".equalsIgnoreCase(venda.getStatus())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Esta venda já foi cancelada"
            );
        }

        // 3. Só permitir cancelar vendas finalizadas
        if (!"FINALIZADA".equalsIgnoreCase(venda.getStatus())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Somente vendas finalizadas podem ser canceladas"
            );
        }

        // 4. Buscar os itens da venda
        List<ItemVenda> itens = itemVendaRepository.findByVendaId(vendaId);

        // Bloquear produtos em ordem crescente para evitar deadlocks.
        List<Long> produtoIdsOrdenados = itens.stream()
                .map(item -> item.getProduto().getId())
                .distinct()
                .sorted()
                .toList();
        if (!produtoIdsOrdenados.isEmpty()) {
            produtoRepository.buscarPorIdsComBloqueioOrdenados(produtoIdsOrdenados);
        }

        // 5. Devolver cada item ao estoque
        for (ItemVenda item : itens) {

            Produto produto = produtoRepository.buscarPorIdComBloqueio(
                    item.getProduto().getId()
            ).orElseThrow(() -> new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Produto não encontrado para devolução ao estoque"
            ));

            // Registrar o estoque antes da devolução
            int estoqueAnterior = produto.getQuantidadeEstoque() == null
                    ? 0
                    : produto.getQuantidadeEstoque();

            if (item.getQuantidade() > Integer.MAX_VALUE - estoqueAnterior) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "O cancelamento excede o limite máximo de estoque para o produto: "
                                + produto.getNome()
                );
            }

            // Devolver a quantidade ao estoque
            produto.setQuantidadeEstoque(
                    estoqueAnterior + item.getQuantidade()
            );

            int estoquePosterior = produto.getQuantidadeEstoque();

            produtoRepository.save(produto);

            // Registrar a movimentação automática do cancelamento
            MovimentacaoEstoque movimentacao = new MovimentacaoEstoque();

            movimentacao.setProduto(produto);
            movimentacao.setVenda(venda);
            movimentacao.setTipo(TipoMovimentacao.CANCELAMENTO);
            movimentacao.setQuantidade(item.getQuantidade());
            movimentacao.setEstoqueAnterior(estoqueAnterior);
            movimentacao.setEstoquePosterior(estoquePosterior);
            movimentacao.setDataMovimentacao(LocalDateTime.now());
            movimentacao.setMotivo(
                    "Devolução automática pelo cancelamento da venda " + vendaId
            );
            movimentacao.setResponsavel("Sistema");

            movimentacaoEstoqueRepository.save(movimentacao);
        }

        // 6. Atualizar o status da venda
        venda.setStatus("CANCELADA");

        return vendaRepository.save(venda);
    }
    @Transactional(readOnly = true)
    public List<Venda> buscarHistorico(
            LocalDateTime dataInicio,
            LocalDateTime dataFim,
            Long clienteId,
            String status) {

        if (dataInicio != null && dataFim != null
                && dataInicio.isAfter(dataFim)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "A data inicial não pode ser maior que a data final"
            );
        }

        if (status != null && status.isBlank()) {
            status = null;
        }

        if (status != null) {
            status = status.trim();
        }

        final String statusFiltro = status;

        Specification<Venda> specification = (root, query, criteriaBuilder) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (dataInicio != null) {
                predicates.add(
                        criteriaBuilder.greaterThanOrEqualTo(
                                root.get("dataVenda"), dataInicio
                        )
                );
            }

            if (dataFim != null) {
                predicates.add(
                        criteriaBuilder.lessThanOrEqualTo(
                                root.get("dataVenda"), dataFim
                        )
                );
            }

            if (clienteId != null) {
                predicates.add(
                        criteriaBuilder.equal(
                                root.get("cliente").get("id"), clienteId
                        )
                );
            }

            if (statusFiltro != null) {
                predicates.add(
                        criteriaBuilder.equal(
                                criteriaBuilder.upper(root.get("status")),
                                statusFiltro.toUpperCase()
                        )
                );
            }

            query.orderBy(criteriaBuilder.desc(root.get("dataVenda")));

            return criteriaBuilder.and(predicates.toArray(new Predicate[0]));
        };

        return vendaRepository.findAll(specification);
    }

@Transactional(readOnly = true)
public RelatorioVendasResumoDTO gerarResumoVendas(
        LocalDateTime dataInicio,
        LocalDateTime dataFim) {

    if (dataInicio != null && dataFim != null && dataInicio.isAfter(dataFim)) {
        throw new IllegalArgumentException(
                "A data inicial não pode ser posterior à data final."
        );
    }

    LocalDateTime inicio = dataInicio != null
            ? dataInicio
            : LocalDateTime.of(1900, 1, 1, 0, 0);

    LocalDateTime fim = dataFim != null
            ? dataFim
            : LocalDateTime.of(9999, 12, 31, 23, 59, 59);
    java.util.List<Object[]> resultados =
            vendaRepository.calcularResumoVendas(inicio, fim);

    Object[] resultado = resultados.get(0);

    BigDecimal totalVendido = new BigDecimal(
            ((Number) resultado[0]).toString()
    );

    Long quantidadeVendas = ((Number) resultado[1]).longValue();

    BigDecimal ticketMedio = BigDecimal.ZERO;

    if (quantidadeVendas > 0) {
        ticketMedio = totalVendido.divide(
                BigDecimal.valueOf(quantidadeVendas),
                2,
                RoundingMode.HALF_UP
        );
    }

    return new RelatorioVendasResumoDTO(
            totalVendido,
            quantidadeVendas,
            ticketMedio
    );
    }


    @Transactional(readOnly = true)
    public List<ProdutoMaisVendidoDTO> gerarRelatorioProdutosMaisVendidos(
            LocalDateTime dataInicio,
            LocalDateTime dataFim,
            String tipoOrdenacao) {

        // 1. Validar as datas
        if (dataInicio == null || dataFim == null) {
            throw new IllegalArgumentException(
                    "A data inicial e a data final são obrigatórias."
            );
        }

        if (dataInicio.isAfter(dataFim)) {
            throw new IllegalArgumentException(
                    "A data inicial não pode ser posterior à data final."
            );
        }

        // 2. Definir ordenação padrão
        if (tipoOrdenacao == null || tipoOrdenacao.isBlank()) {
            tipoOrdenacao = "QUANTIDADE";
        }

        tipoOrdenacao = tipoOrdenacao.trim().toUpperCase();

        // 3. Validar tipo de ordenação
        if (!tipoOrdenacao.equals("QUANTIDADE")
                && !tipoOrdenacao.equals("FATURAMENTO")) {
            throw new IllegalArgumentException(
                    "Tipo de ordenação inválido. Use QUANTIDADE ou FATURAMENTO."
            );
        }

        // 4. Buscar os 10 produtos mais vendidos
        List<Object[]> resultados =
                vendaRepository.buscarProdutosMaisVendidos(
                        dataInicio,
                        dataFim,
                        tipoOrdenacao,
                        PageRequest.of(0, 10)
                );

        // 5. Calcular o faturamento total dos produtos retornados
        // Buscar o faturamento de todas as vendas finalizadas no período
        List<Object[]> resumo =
                vendaRepository.calcularResumoVendas(dataInicio, dataFim);

        BigDecimal faturamentoGeral =
                new BigDecimal(resumo.get(0)[0].toString());

        // 6. Converter resultados para DTO
        List<ProdutoMaisVendidoDTO> relatorio = new ArrayList<>();

        int posicao = 1;

        for (Object[] resultado : resultados) {

            Long produtoId = ((Number) resultado[0]).longValue();

            String nomeProduto = (String) resultado[1];

            Long quantidadeVendida =
                    ((Number) resultado[2]).longValue();

            BigDecimal valorTotalVendido =
                    new BigDecimal(resultado[3].toString());

            BigDecimal percentualParticipacao = BigDecimal.ZERO;

            if (faturamentoGeral.compareTo(BigDecimal.ZERO) > 0) {
                percentualParticipacao = valorTotalVendido
                        .multiply(BigDecimal.valueOf(100))
                        .divide(faturamentoGeral, 2, RoundingMode.HALF_UP);
            }

            relatorio.add(new ProdutoMaisVendidoDTO(
                    posicao,
                    produtoId,
                    nomeProduto,
                    quantidadeVendida,
                    valorTotalVendido,
                    percentualParticipacao
            ));

            posicao++;
        }

        return relatorio;
    }
    @Transactional(readOnly = true)
    public List<CategoriaMaisVendidaDTO> gerarRelatorioVendasPorCategoria(
            LocalDateTime dataInicio,
            LocalDateTime dataFim) {

        // 1. Validar as datas
        if (dataInicio == null || dataFim == null) {
            throw new IllegalArgumentException(
                    "A data inicial e a data final são obrigatórias."
            );
        }

        if (dataInicio.isAfter(dataFim)) {
            throw new IllegalArgumentException(
                    "A data inicial não pode ser posterior à data final."
            );
        }

        // 2. Buscar vendas agrupadas por categoria
        List<Object[]> resultados =
                vendaRepository.buscarVendasPorCategoria(
                        dataInicio,
                        dataFim
                );

        // 3. Buscar faturamento geral de todas as vendas
        List<Object[]> resumo =
                vendaRepository.calcularResumoVendas(
                        dataInicio,
                        dataFim
                );

        BigDecimal faturamentoGeral =
                new BigDecimal(resumo.get(0)[0].toString());

        // 4. Montar relatório
        List<CategoriaMaisVendidaDTO> relatorio = new ArrayList<>();

        int posicao = 1;

        for (Object[] linha : resultados) {

            String categoria = (String) linha[0];

            Long quantidadeVendida =
                    ((Number) linha[1]).longValue();

            BigDecimal valorTotalVendido =
                    new BigDecimal(linha[2].toString());

            BigDecimal percentualParticipacao = BigDecimal.ZERO;

            if (faturamentoGeral.compareTo(BigDecimal.ZERO) > 0) {
                percentualParticipacao = valorTotalVendido
                        .multiply(BigDecimal.valueOf(100))
                        .divide(faturamentoGeral, 2, RoundingMode.HALF_UP);
            }

            relatorio.add(new CategoriaMaisVendidaDTO(
                    posicao,
                    categoria,
                    quantidadeVendida,
                    valorTotalVendido,
                    percentualParticipacao
            ));

            posicao++;
        }

        return relatorio;
    }

    @Transactional(readOnly = true)
    public List<FaturamentoDiarioDTO> gerarFaturamentoPorDia(
            LocalDateTime dataInicio,
            LocalDateTime dataFim) {

        if (dataInicio == null || dataFim == null) {
            throw new IllegalArgumentException(
                    "A data inicial e a data final são obrigatórias."
            );
        }

        if (dataInicio.isAfter(dataFim)) {
            throw new IllegalArgumentException(
                    "A data inicial não pode ser posterior à data final."
            );
        }

        List<Object[]> resultados =
                vendaRepository.buscarFaturamentoPorDia(
                        dataInicio,
                        dataFim
                );

        List<FaturamentoDiarioDTO> relatorio = new ArrayList<>();

        for (Object[] linha : resultados) {

            LocalDate data = LocalDate.parse(linha[0].toString());

            BigDecimal faturamento =
                    new BigDecimal(linha[1].toString());

            relatorio.add(
                    new FaturamentoDiarioDTO(data, faturamento)
            );
        }

        return relatorio;
    }

    @Transactional(readOnly = true)
    public RelatorioGerencialDTO gerarRelatorioGerencial(
            LocalDateTime dataInicio,
            LocalDateTime dataFim) {

        // Validar datas
        if (dataInicio == null || dataFim == null) {
            throw new IllegalArgumentException(
                    "A data inicial e a data final são obrigatórias."
            );
        }

        if (dataInicio.isAfter(dataFim)) {
            throw new IllegalArgumentException(
                    "A data inicial não pode ser posterior à data final."
            );
        }

        // Buscar resumo geral
        RelatorioVendasResumoDTO resumo =
                gerarResumoVendas(dataInicio, dataFim);

        // Buscar os 10 produtos mais vendidos por quantidade
        List<ProdutoMaisVendidoDTO> produtos =
                gerarRelatorioProdutosMaisVendidos(
                        dataInicio,
                        dataFim,
                        "QUANTIDADE"
                );

        // Buscar categorias com maior faturamento
        List<CategoriaMaisVendidaDTO> categorias =
                gerarRelatorioVendasPorCategoria(
                        dataInicio,
                        dataFim
                );

        // Montar relatório consolidado
        return new RelatorioGerencialDTO(
                resumo.totalVendido(),
                resumo.quantidadeVendas(),
                resumo.ticketMedio(),
                produtos,
                categorias
        );
    }



}

