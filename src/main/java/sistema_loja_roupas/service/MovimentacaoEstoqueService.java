
package sistema_loja_roupas.service;
import sistema_loja_roupas.dto.MovimentacaoEstoqueRequest;
import sistema_loja_roupas.entity.MovimentacaoEstoque;
import sistema_loja_roupas.entity.Produto;
import sistema_loja_roupas.entity.TipoMovimentacao;
import sistema_loja_roupas.repository.MovimentacaoEstoqueRepository;
import sistema_loja_roupas.repository.ProdutoRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.time.LocalDateTime;
import java.util.List;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;
import java.util.ArrayList;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.format.DateTimeFormatter;
import sistema_loja_roupas.dto.RelatorioMovimentacaoEstoqueResponse;
import sistema_loja_roupas.dto.MovimentacaoEstoqueDiariaResponse;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;
import java.time.LocalDate;
import sistema_loja_roupas.dto.MovimentacaoEstoqueMensalResponse;
import java.time.YearMonth;



@Service
public class MovimentacaoEstoqueService {

    private final MovimentacaoEstoqueRepository movimentacaoRepository;
    private final ProdutoRepository produtoRepository;

    public MovimentacaoEstoqueService(
            MovimentacaoEstoqueRepository movimentacaoRepository,
            ProdutoRepository produtoRepository) {

        this.movimentacaoRepository = movimentacaoRepository;
        this.produtoRepository = produtoRepository;
    }

    @Transactional
    public MovimentacaoEstoque registrarMovimentacao(
            MovimentacaoEstoqueRequest request) {

        Produto produto = produtoRepository.buscarPorIdComBloqueio(request.getProdutoId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Produto não encontrado: " + request.getProdutoId()
                ));

        if (!Boolean.TRUE.equals(produto.getAtivo())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Não é possível movimentar o estoque de um produto inativo."
            );
        }

        if (request.getQuantidade() == null || request.getQuantidade() <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "A quantidade deve ser maior que zero."
            );
        }

        if (produto.getQuantidadeEstoque() == null) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "O produto não possui uma quantidade de estoque válida."
            );
        }

        TipoMovimentacao tipo;

        try {
            tipo = TipoMovimentacao.valueOf(
                    request.getTipo().trim().toUpperCase()
            );
        } catch (Exception e) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Tipo inválido. Informe ENTRADA ou SAIDA."
            );
        }

        if (tipo != TipoMovimentacao.ENTRADA
                && tipo != TipoMovimentacao.SAIDA) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Movimentações manuais permitem somente ENTRADA ou SAIDA."
            );
        }

        int estoqueAnterior = produto.getQuantidadeEstoque();
        int quantidade = request.getQuantidade();
        int estoquePosterior;

        if (tipo == TipoMovimentacao.ENTRADA) {

            if (quantidade > Integer.MAX_VALUE - estoqueAnterior) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "A quantidade informada ultrapassa o limite máximo de estoque."
                );
            }

            estoquePosterior = estoqueAnterior + quantidade;

        } else {

            if (quantidade > estoqueAnterior) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Estoque insuficiente. Estoque disponível: "
                                + estoqueAnterior
                );
            }

            estoquePosterior = estoqueAnterior - quantidade;
        }

        produto.setQuantidadeEstoque(estoquePosterior);
        produtoRepository.save(produto);

        MovimentacaoEstoque movimentacao = new MovimentacaoEstoque();

        movimentacao.setProduto(produto);
        movimentacao.setTipo(tipo);
        movimentacao.setQuantidade(quantidade);
        movimentacao.setEstoqueAnterior(estoqueAnterior);
        movimentacao.setEstoquePosterior(estoquePosterior);
        movimentacao.setDataMovimentacao(LocalDateTime.now());
        movimentacao.setMotivo(request.getMotivo().trim());
        movimentacao.setResponsavel(
                request.getResponsavel() != null
                        ? request.getResponsavel().trim()
                        : null
        );

        return movimentacaoRepository.save(movimentacao);
    }

    @Transactional(readOnly = true)
    public List<MovimentacaoEstoque> listarTodas() {
        return movimentacaoRepository
                .findAllByOrderByDataMovimentacaoDesc();
    }

    @Transactional(readOnly = true)
    public List<MovimentacaoEstoque> listarPorProduto(Long produtoId) {

        if (!produtoRepository.existsById(produtoId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Produto não encontrado: " + produtoId
            );
        }

        return movimentacaoRepository
                .findByProdutoIdOrderByDataMovimentacaoDesc(produtoId);
    }

    @Transactional(readOnly = true)
    public List<MovimentacaoEstoque> buscarComFiltros(
            LocalDateTime dataInicio,
            LocalDateTime dataFim,
            String tipo,
            Long produtoId) {

        if (dataInicio != null && dataFim != null
                && dataInicio.isAfter(dataFim)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "A data inicial não pode ser maior que a data final"
            );
        }

        TipoMovimentacao tipoFiltro = null;

        if (tipo != null && !tipo.isBlank()) {
            try {
                tipoFiltro = TipoMovimentacao.valueOf(
                        tipo.trim().toUpperCase()
                );
            } catch (IllegalArgumentException e) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Tipo inválido. Use ENTRADA, SAIDA, VENDA ou CANCELAMENTO"
                );
            }
        }
        final TipoMovimentacao tipoFiltroFinal = tipoFiltro;

        if (produtoId != null && !produtoRepository.existsById(produtoId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Produto não encontrado com ID: " + produtoId
            );
        }

        Specification<MovimentacaoEstoque> especificacao = (root, query, criteriaBuilder) -> {

            List<Predicate> condicoes = new ArrayList<>();

            if (dataInicio != null) {
                condicoes.add(
                        criteriaBuilder.greaterThanOrEqualTo(
                                root.<LocalDateTime>get("dataMovimentacao"),
                                dataInicio
                        )
                );
            }

            if (dataFim != null) {
                condicoes.add(
                        criteriaBuilder.lessThanOrEqualTo(
                                root.<LocalDateTime>get("dataMovimentacao"),
                                dataFim
                        )
                );
            }

            if (tipoFiltroFinal != null) {
                condicoes.add(
                        criteriaBuilder.equal(
                                root.get("tipo"),
                                tipoFiltroFinal
                        )
                );
            }

            if (produtoId != null) {
                condicoes.add(
                        criteriaBuilder.equal(
                                root.get("produto").get("id"),
                                produtoId
                        )
                );
            }

            query.orderBy(
                    criteriaBuilder.desc(root.get("dataMovimentacao"))
            );

            return criteriaBuilder.and(
                    condicoes.toArray(new Predicate[0])
            );
        };

        return movimentacaoRepository.findAll(especificacao);
    }
    @Transactional(readOnly = true)
    public Page<MovimentacaoEstoque> listarPaginado(Pageable pageable) {

        return movimentacaoRepository.findAll(
                pageable
        );
    }

    @Transactional(readOnly = true)
    public Page<MovimentacaoEstoque> buscarComFiltrosPaginado(
            LocalDateTime dataInicio,
            LocalDateTime dataFim,
            String tipo,
            Long produtoId,
            Pageable pageable) {

        if (dataInicio != null && dataFim != null
                && dataInicio.isAfter(dataFim)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "A data inicial não pode ser maior que a data final"
            );
        }

        TipoMovimentacao tipoFiltro = null;

        if (tipo != null && !tipo.isBlank()) {
            try {
                tipoFiltro = TipoMovimentacao.valueOf(
                        tipo.trim().toUpperCase()
                );
            } catch (IllegalArgumentException e) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Tipo inválido. Use ENTRADA, SAIDA, VENDA ou CANCELAMENTO"
                );
            }
        }

        final TipoMovimentacao tipoFiltroFinal = tipoFiltro;

        if (produtoId != null && !produtoRepository.existsById(produtoId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Produto não encontrado com ID: " + produtoId
            );
        }

        Specification<MovimentacaoEstoque> especificacao =
                (root, query, criteriaBuilder) -> {

                    List<Predicate> condicoes = new ArrayList<>();

                    if (dataInicio != null) {
                        condicoes.add(
                                criteriaBuilder.greaterThanOrEqualTo(
                                        root.<LocalDateTime>get("dataMovimentacao"),
                                        dataInicio
                                )
                        );
                    }

                    if (dataFim != null) {
                        condicoes.add(
                                criteriaBuilder.lessThanOrEqualTo(
                                        root.<LocalDateTime>get("dataMovimentacao"),
                                        dataFim
                                )
                        );
                    }

                    if (tipoFiltroFinal != null) {
                        condicoes.add(
                                criteriaBuilder.equal(
                                        root.get("tipo"),
                                        tipoFiltroFinal
                                )
                        );
                    }

                    if (produtoId != null) {
                        condicoes.add(
                                criteriaBuilder.equal(
                                        root.get("produto").get("id"),
                                        produtoId
                                )
                        );
                    }

                    return criteriaBuilder.and(
                            condicoes.toArray(new Predicate[0])
                    );
                };

        return movimentacaoRepository.findAll(
                especificacao,
                pageable
        );
    }

    @Transactional(readOnly = true)
    public RelatorioMovimentacaoEstoqueResponse gerarRelatorioMovimentacoes(
            LocalDateTime dataInicio,
            LocalDateTime dataFim) {

        if (dataInicio == null || dataFim == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Informe a data inicial e a data final."
            );
        }

        if (dataInicio.isAfter(dataFim)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "A data inicial não pode ser maior que a data final."
            );
        }

        Long totalEntradas = movimentacaoRepository.somarQuantidadePorTipo(
                TipoMovimentacao.ENTRADA,
                dataInicio,
                dataFim
        );

        Long totalSaidas = movimentacaoRepository.somarQuantidadePorTipo(
                TipoMovimentacao.SAIDA,
                dataInicio,
                dataFim
        );

        Long totalVendas = movimentacaoRepository.somarQuantidadePorTipo(
                TipoMovimentacao.VENDA,
                dataInicio,
                dataFim
        );

        Long totalCancelamentos = movimentacaoRepository.somarQuantidadePorTipo(
                TipoMovimentacao.CANCELAMENTO,
                dataInicio,
                dataFim
        );
        Long totalMovimentacoes =
                movimentacaoRepository.count(
                        (root, query, criteriaBuilder) ->
                                criteriaBuilder.between(
                                        root.get("dataMovimentacao"),
                                        dataInicio,
                                        dataFim
                                )
                );

        Long saldoLiquidoEstoque =
                totalEntradas
                        + totalCancelamentos
                        - totalSaidas
                        - totalVendas;

        return new RelatorioMovimentacaoEstoqueResponse(
                totalEntradas,
                totalSaidas,
                totalVendas,
                totalCancelamentos,
                totalMovimentacoes,
                saldoLiquidoEstoque
        );
    }

    @Transactional(readOnly = true)
    public byte[] exportarRelatorioExcel(
            LocalDateTime dataInicio,
            LocalDateTime dataFim) {

        RelatorioMovimentacaoEstoqueResponse relatorio =
                gerarRelatorioMovimentacoes(dataInicio, dataFim);

        try (Workbook workbook = new XSSFWorkbook();
             ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {

            Sheet sheet = workbook.createSheet("Relatório de Estoque");

            String[] colunas = {
                    "Indicador",
                    "Quantidade"
            };

            Row cabecalho = sheet.createRow(0);

            CellStyle estiloCabecalho = workbook.createCellStyle();
            Font fonteCabecalho = workbook.createFont();
            fonteCabecalho.setBold(true);
            estiloCabecalho.setFont(fonteCabecalho);

            for (int i = 0; i < colunas.length; i++) {
                Cell celula = cabecalho.createCell(i);
                celula.setCellValue(colunas[i]);
                celula.setCellStyle(estiloCabecalho);
            }

            String[][] indicadores = {
                    {"Total de Entradas", relatorio.getTotalEntradas().toString()},
                    {"Total de Saídas", relatorio.getTotalSaidas().toString()},
                    {"Total de Vendas", relatorio.getTotalVendas().toString()},
                    {"Total de Cancelamentos", relatorio.getTotalCancelamentos().toString()},
                    {"Total de Movimentações", relatorio.getTotalMovimentacoes().toString()},
                    {"Saldo Líquido de Estoque", relatorio.getSaldoLiquidoEstoque().toString()}
            };

            int numeroLinha = 1;

            for (String[] indicador : indicadores) {
                Row linha = sheet.createRow(numeroLinha++);

                linha.createCell(0).setCellValue(indicador[0]);
                linha.createCell(1).setCellValue(
                        Long.parseLong(indicador[1])
                );
            }

            Row periodo = sheet.createRow(numeroLinha + 1);
            periodo.createCell(0).setCellValue("Data Inicial");
            periodo.createCell(1).setCellValue(dataInicio.toString());

            Row periodoFim = sheet.createRow(numeroLinha + 2);
            periodoFim.createCell(0).setCellValue("Data Final");
            periodoFim.createCell(1).setCellValue(dataFim.toString());

            sheet.autoSizeColumn(0);
            sheet.autoSizeColumn(1);

            workbook.write(outputStream);

            return outputStream.toByteArray();

        } catch (IOException e) {
            throw new IllegalStateException(
                    "Erro ao exportar relatório de movimentações.",
                    e
            );
        }
    }



    @Transactional(readOnly = true)
    public byte[] exportarExcel(
            LocalDateTime dataInicio,
            LocalDateTime dataFim,
            String tipo,
            Long produtoId) {

        List<MovimentacaoEstoque> movimentacoes =
                buscarComFiltros(
                        dataInicio,
                        dataFim,
                        tipo,
                        produtoId
                );

        try (Workbook workbook = new XSSFWorkbook();
             ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {

            Sheet sheet = workbook.createSheet("Movimentações");

            // Estilo do cabeçalho
            CellStyle estiloCabecalho = workbook.createCellStyle();

            Font fonteCabecalho = workbook.createFont();
            fonteCabecalho.setBold(true);
            estiloCabecalho.setFont(fonteCabecalho);

            String[] colunas = {
                    "ID",
                    "Data e Hora",
                    "Produto ID",
                    "Produto",
                    "Tipo",
                    "Quantidade",
                    "Estoque Anterior",
                    "Estoque Posterior",
                    "Motivo",
                    "Responsável",
                    "Venda ID"
            };

            Row cabecalho = sheet.createRow(0);

            for (int i = 0; i < colunas.length; i++) {
                Cell celula = cabecalho.createCell(i);
                celula.setCellValue(colunas[i]);
                celula.setCellStyle(estiloCabecalho);
            }

            DateTimeFormatter formatador =
                    DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");

            int numeroLinha = 1;

            for (MovimentacaoEstoque movimentacao : movimentacoes) {

                Row linha = sheet.createRow(numeroLinha++);

                linha.createCell(0).setCellValue(movimentacao.getId());

                linha.createCell(1).setCellValue(
                        movimentacao.getDataMovimentacao() != null
                                ? movimentacao.getDataMovimentacao().format(formatador)
                                : ""
                );

                linha.createCell(2).setCellValue(
                        movimentacao.getProduto().getId()
                );

                linha.createCell(3).setCellValue(
                        movimentacao.getProduto().getNome()
                );

                linha.createCell(4).setCellValue(
                        movimentacao.getTipo().name()
                );

                linha.createCell(5).setCellValue(
                        movimentacao.getQuantidade()
                );

                linha.createCell(6).setCellValue(
                        movimentacao.getEstoqueAnterior()
                );

                linha.createCell(7).setCellValue(
                        movimentacao.getEstoquePosterior()
                );

                linha.createCell(8).setCellValue(
                        movimentacao.getMotivo() != null
                                ? movimentacao.getMotivo()
                                : ""
                );

                linha.createCell(9).setCellValue(
                        movimentacao.getResponsavel() != null
                                ? movimentacao.getResponsavel()
                                : ""
                );

                Cell celulaVenda = linha.createCell(10);

                if (movimentacao.getVenda() != null) {
                    celulaVenda.setCellValue(movimentacao.getVenda().getId());
                }
            }

            // Ajustar automaticamente a largura das colunas
            for (int i = 0; i < colunas.length; i++) {
                sheet.autoSizeColumn(i);
            }

            workbook.write(outputStream);

            return outputStream.toByteArray();

        } catch (IOException e) {
            throw new IllegalStateException(
                    "Erro ao gerar a planilha Excel das movimentações.",
                    e
            );
        }
    }
    public List<MovimentacaoEstoqueDiariaResponse> gerarRelatorioDiario(
            LocalDateTime dataInicio,
            LocalDateTime dataFim) {

        if (dataInicio == null || dataFim == null) {
            throw new IllegalArgumentException(
                    "As datas inicial e final são obrigatórias."
            );
        }

        if (dataInicio.isAfter(dataFim)) {
            throw new IllegalArgumentException(
                    "A data inicial não pode ser posterior à data final."
            );
        }

        List<MovimentacaoEstoque> movimentacoes =
                movimentacaoRepository.buscarMovimentacoesDoPeriodo(
                        dataInicio,
                        dataFim
                );

        Map<LocalDate, List<MovimentacaoEstoque>> agrupadas =
                movimentacoes.stream()
                        .collect(Collectors.groupingBy(
                                m -> m.getDataMovimentacao().toLocalDate(),
                                TreeMap::new,
                                Collectors.toList()
                        ));

        List<MovimentacaoEstoqueDiariaResponse> relatorio =
                new ArrayList<>();

        for (Map.Entry<LocalDate, List<MovimentacaoEstoque>> entrada
                : agrupadas.entrySet()) {

            List<MovimentacaoEstoque> lista = entrada.getValue();

            Long totalEntradas = lista.stream()
                    .filter(m -> m.getTipo() == TipoMovimentacao.ENTRADA)
                    .mapToLong(MovimentacaoEstoque::getQuantidade)
                    .sum();

            Long totalSaidas = lista.stream()
                    .filter(m -> m.getTipo() == TipoMovimentacao.SAIDA)
                    .mapToLong(MovimentacaoEstoque::getQuantidade)
                    .sum();

            Long totalVendas = lista.stream()
                    .filter(m -> m.getTipo() == TipoMovimentacao.VENDA)
                    .mapToLong(MovimentacaoEstoque::getQuantidade)
                    .sum();

            Long totalCancelamentos = lista.stream()
                    .filter(m -> m.getTipo() == TipoMovimentacao.CANCELAMENTO)
                    .mapToLong(MovimentacaoEstoque::getQuantidade)
                    .sum();

            relatorio.add(new MovimentacaoEstoqueDiariaResponse(
                    entrada.getKey(),
                    totalEntradas,
                    totalSaidas,
                    totalVendas,
                    totalCancelamentos
            ));
        }

        return relatorio;
    }
    public byte[] exportarRelatorioDiarioExcel(
            LocalDateTime dataInicio,
            LocalDateTime dataFim) {

        List<MovimentacaoEstoqueDiariaResponse> relatorio =
                gerarRelatorioDiario(dataInicio, dataFim);

        try (Workbook workbook = new XSSFWorkbook();
             ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {

            Sheet sheet = workbook.createSheet("Relatório Diário");

            Row cabecalho = sheet.createRow(0);

            String[] colunas = {
                    "Data",
                    "Total de Entradas",
                    "Total de Saídas",
                    "Total de Vendas",
                    "Total de Cancelamentos",
                    "Saldo Líquido"
            };

            for (int i = 0; i < colunas.length; i++) {
                cabecalho.createCell(i).setCellValue(colunas[i]);
            }

            int numeroLinha = 1;

            for (MovimentacaoEstoqueDiariaResponse item : relatorio) {

                Row linha = sheet.createRow(numeroLinha++);

                linha.createCell(0).setCellValue(
                        item.getData().toString()
                );

                linha.createCell(1).setCellValue(item.getTotalEntradas());
                linha.createCell(2).setCellValue(item.getTotalSaidas());
                linha.createCell(3).setCellValue(item.getTotalVendas());
                linha.createCell(4).setCellValue(item.getTotalCancelamentos());
                linha.createCell(5).setCellValue(item.getSaldoLiquido());
            }

            for (int i = 0; i < colunas.length; i++) {
                sheet.autoSizeColumn(i);
            }

            workbook.write(outputStream);

            return outputStream.toByteArray();

        } catch (IOException e) {
            throw new RuntimeException(
                    "Erro ao exportar relatório diário para Excel.",
                    e
            );
        }
    }
    public List<MovimentacaoEstoqueMensalResponse> gerarRelatorioMensal(
            LocalDateTime dataInicio,
            LocalDateTime dataFim) {

        if (dataInicio == null || dataFim == null) {
            throw new IllegalArgumentException(
                    "As datas inicial e final são obrigatórias."
            );
        }

        if (dataInicio.isAfter(dataFim)) {
            throw new IllegalArgumentException(
                    "A data inicial não pode ser posterior à data final."
            );
        }

        List<MovimentacaoEstoque> movimentacoes =
                movimentacaoRepository.buscarMovimentacoesDoPeriodo(
                        dataInicio,
                        dataFim
                );

        Map<YearMonth, List<MovimentacaoEstoque>> agrupadas =
                movimentacoes.stream()
                        .collect(Collectors.groupingBy(
                                m -> YearMonth.from(m.getDataMovimentacao()),
                                TreeMap::new,
                                Collectors.toList()
                        ));

        List<MovimentacaoEstoqueMensalResponse> relatorio =
                new ArrayList<>();

        for (Map.Entry<YearMonth, List<MovimentacaoEstoque>> entrada
                : agrupadas.entrySet()) {

            List<MovimentacaoEstoque> lista = entrada.getValue();

            Long totalEntradas = lista.stream()
                    .filter(m -> m.getTipo() == TipoMovimentacao.ENTRADA)
                    .mapToLong(MovimentacaoEstoque::getQuantidade)
                    .sum();

            Long totalSaidas = lista.stream()
                    .filter(m -> m.getTipo() == TipoMovimentacao.SAIDA)
                    .mapToLong(MovimentacaoEstoque::getQuantidade)
                    .sum();

            Long totalVendas = lista.stream()
                    .filter(m -> m.getTipo() == TipoMovimentacao.VENDA)
                    .mapToLong(MovimentacaoEstoque::getQuantidade)
                    .sum();

            Long totalCancelamentos = lista.stream()
                    .filter(m -> m.getTipo() == TipoMovimentacao.CANCELAMENTO)
                    .mapToLong(MovimentacaoEstoque::getQuantidade)
                    .sum();

            relatorio.add(new MovimentacaoEstoqueMensalResponse(
                    entrada.getKey(),
                    totalEntradas,
                    totalSaidas,
                    totalVendas,
                    totalCancelamentos
            ));
        }

        return relatorio;
    }
    public byte[] exportarRelatorioMensalExcel(
            LocalDateTime dataInicio,
            LocalDateTime dataFim) {

        List<MovimentacaoEstoqueMensalResponse> relatorio =
                gerarRelatorioMensal(dataInicio, dataFim);

        try (Workbook workbook = new XSSFWorkbook();
             ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {

            Sheet sheet = workbook.createSheet("Relatório Mensal");

            Row cabecalho = sheet.createRow(0);

            String[] colunas = {
                    "Mês",
                    "Total de Entradas",
                    "Total de Saídas",
                    "Total de Vendas",
                    "Total de Cancelamentos",
                    "Saldo Líquido"
            };

            for (int i = 0; i < colunas.length; i++) {
                cabecalho.createCell(i).setCellValue(colunas[i]);
            }

            int numeroLinha = 1;

            for (MovimentacaoEstoqueMensalResponse item : relatorio) {

                Row linha = sheet.createRow(numeroLinha++);

                linha.createCell(0).setCellValue(
                        item.getMes().toString()
                );

                linha.createCell(1).setCellValue(item.getTotalEntradas());
                linha.createCell(2).setCellValue(item.getTotalSaidas());
                linha.createCell(3).setCellValue(item.getTotalVendas());
                linha.createCell(4).setCellValue(item.getTotalCancelamentos());
                linha.createCell(5).setCellValue(item.getSaldoLiquido());
            }

            for (int i = 0; i < colunas.length; i++) {
                sheet.autoSizeColumn(i);
            }

            workbook.write(outputStream);

            return outputStream.toByteArray();

        } catch (IOException e) {
            throw new RuntimeException(
                    "Erro ao exportar relatório mensal para Excel.",
                    e
            );
        }
    }


}
