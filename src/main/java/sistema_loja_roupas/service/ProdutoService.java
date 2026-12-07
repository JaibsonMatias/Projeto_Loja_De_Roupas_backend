
package sistema_loja_roupas.service;

import sistema_loja_roupas.entity.Produto;
import sistema_loja_roupas.entity.Categoria;
import sistema_loja_roupas.entity.Marca;
import sistema_loja_roupas.repository.ProdutoRepository;
import sistema_loja_roupas.repository.CategoriaRepository;
import sistema_loja_roupas.repository.MarcaRepository;
import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import sistema_loja_roupas.repository.ItemVendaRepository;
import sistema_loja_roupas.entity.Fornecedor;
import sistema_loja_roupas.repository.FornecedorRepository;

import java.util.List;

import sistema_loja_roupas.dto.ProdutoEstoqueResponse;
import sistema_loja_roupas.dto.RelatorioEstoqueResponse;

import java.math.BigDecimal;

import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.ByteArrayOutputStream;
import java.io.IOException;

import org.springframework.web.multipart.MultipartFile;
import org.springframework.beans.factory.annotation.Value;


import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.UUID;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;

@Service
public class ProdutoService {
    private static final long MAX_IMAGE_PIXELS = 25_000_000L;

    @Value("${app.upload-dir:uploads}")
    private String uploadDir;

    private final ItemVendaRepository itemVendaRepository;
    private final ProdutoRepository produtoRepository;
    private final CategoriaRepository categoriaRepository;
    private final MarcaRepository marcaRepository;
    private final FornecedorRepository fornecedorRepository;

    public ProdutoService(
            ProdutoRepository produtoRepository,
            CategoriaRepository categoriaRepository,
            MarcaRepository marcaRepository,
            ItemVendaRepository itemVendaRepository,
            FornecedorRepository fornecedorRepository) {

        this.produtoRepository = produtoRepository;
        this.categoriaRepository = categoriaRepository;
        this.marcaRepository = marcaRepository;
        this.itemVendaRepository = itemVendaRepository;
        this.fornecedorRepository = fornecedorRepository;
    }

    public Produto cadastrar(Produto produto) {
        validarValoresMonetarios(produto);

        String codigo = produto.getCodigoBarras();

        if (codigo != null && !codigo.isBlank()
                && produtoRepository.existsByCodigoBarras(codigo)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Já existe um produto cadastrado com este código de barras"
            );
        }

        if (produto.getCategoriaRelacionada() != null
                && produto.getCategoriaRelacionada().getId() != null) {

            Categoria categoria = categoriaRepository.findById(
                    produto.getCategoriaRelacionada().getId()
            ).orElseThrow(() -> new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Categoria não encontrada"
            ));

            produto.setCategoriaRelacionada(categoria);
        }

        if (produto.getMarca() != null
                && produto.getMarca().getId() != null) {

            Marca marca = marcaRepository.findById(
                    produto.getMarca().getId()
            ).orElseThrow(() -> new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Marca não encontrada"
            ));

            produto.setMarca(marca);
        }
        if (produto.getFornecedor() != null
                && produto.getFornecedor().getId() != null) {

            Fornecedor fornecedor = fornecedorRepository.findById(
                    produto.getFornecedor().getId()
            ).orElseThrow(() -> new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Fornecedor não encontrado"
            ));

            produto.setFornecedor(fornecedor);
        }

        return produtoRepository.save(produto);
    }


    private void validarValoresMonetarios(Produto produto) {
        validarValorMonetario("preço", produto.getPreco());
        validarValorMonetario("preço de custo", produto.getPrecoCusto());
    }

    private void validarValorMonetario(String campo, BigDecimal valor) {
        if (valor == null) {
            return;
        }

        BigDecimal normalizado = valor.stripTrailingZeros();
        int casasDecimais = Math.max(normalizado.scale(), 0);
        int digitosInteiros = normalizado.precision() - normalizado.scale();

        if (valor.signum() < 0 || casasDecimais > 2 || digitosInteiros > 8) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "O " + campo + " deve ser não negativo, ter no máximo duas casas decimais e respeitar o limite de 10 dígitos."
            );
        }
    }

    public List<Produto> listarTodos() {
        return produtoRepository.findAll();
    }

    public List<Produto> listarProdutosComEstoqueBaixo() {
        return produtoRepository.buscarProdutosComEstoqueBaixo();
    }

    public List<ProdutoEstoqueResponse> listarSituacaoEstoque() {

        return produtoRepository.findAll()
                .stream()
                .filter(produto -> Boolean.TRUE.equals(produto.getAtivo()))
                .map(produto -> {

                    String situacao = produto.getQuantidadeEstoque()
                            <= produto.getEstoqueMinimo()
                            ? "ESTOQUE BAIXO"
                            : "ESTOQUE NORMAL";

                    return new ProdutoEstoqueResponse(
                            produto.getId(),
                            produto.getNome(),
                            produto.getQuantidadeEstoque(),
                            produto.getEstoqueMinimo(),
                            situacao
                    );
                })
                .toList();
    }

    public Produto buscarPorId(Long id) {
        return produtoRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Produto não encontrado: " + id
                ));
    }

    public Produto atualizar(Long id, Produto dados) {
        validarValoresMonetarios(dados);

        Produto produto = buscarPorId(id);

        String codigoBarras = dados.getCodigoBarras();
        if (codigoBarras != null && !codigoBarras.isBlank()
                && produtoRepository.existsByCodigoBarrasAndIdNot(codigoBarras, id)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Já existe outro produto cadastrado com este código de barras"
            );
        }
        produto.setNome(dados.getNome());
        produto.setDescricao(dados.getDescricao());
        produto.setPreco(dados.getPreco());
        produto.setPrecoCusto(dados.getPrecoCusto());
        produto.setQuantidadeEstoque(dados.getQuantidadeEstoque());
        produto.setEstoqueMinimo(dados.getEstoqueMinimo());
        produto.setCodigoBarras(dados.getCodigoBarras());
        produto.setCategoria(dados.getCategoria());
        produto.setAtivo(dados.getAtivo());

        if (dados.getCategoriaRelacionada() != null
                && dados.getCategoriaRelacionada().getId() != null) {

            Categoria categoria = categoriaRepository.findById(
                    dados.getCategoriaRelacionada().getId()
            ).orElseThrow(() -> new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Categoria não encontrada"
            ));

            produto.setCategoriaRelacionada(categoria);
        } else {
            produto.setCategoriaRelacionada(null);
        }

        if (dados.getMarca() != null
                && dados.getMarca().getId() != null) {

            Marca marca = marcaRepository.findById(
                    dados.getMarca().getId()
            ).orElseThrow(() -> new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Marca não encontrada"
            ));

            produto.setMarca(marca);
        } else {
            produto.setMarca(null);
        }
        if (dados.getFornecedor() != null
                && dados.getFornecedor().getId() != null) {

            Fornecedor fornecedor = fornecedorRepository.findById(
                    dados.getFornecedor().getId()
            ).orElseThrow(() -> new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Fornecedor não encontrado"
            ));

            produto.setFornecedor(fornecedor);
        } else {
            produto.setFornecedor(null);
        }

        return produtoRepository.save(produto);
    }

    public void excluir(Long id) {
        Produto produto = buscarPorId(id);

        boolean possuiVendas = itemVendaRepository.existsByProdutoId(id);

        if (possuiVendas) {
            throw new IllegalStateException(
                    "Não é possível excluir este produto, pois ele possui histórico de vendas. " +
                            "Inative o produto para impedir novas movimentações."
            );
        }

        produtoRepository.delete(produto);
    }

    public Produto inativar(Long id) {
        Produto produto = buscarPorId(id);

        if (Boolean.FALSE.equals(produto.getAtivo())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Este produto já está inativo."
            );
        }

        produto.setAtivo(false);

        return produtoRepository.save(produto);
    }

    public Produto reativar(Long id) {
        Produto produto = buscarPorId(id);

        if (Boolean.TRUE.equals(produto.getAtivo())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Este produto já está ativo."
            );
        }

        produto.setAtivo(true);

        return produtoRepository.save(produto);
    }

    public RelatorioEstoqueResponse gerarRelatorioEstoque() {

        Long totalProdutos = produtoRepository.contarProdutosAtivos();

        Long produtosEstoqueBaixo =
                produtoRepository.contarProdutosComEstoqueBaixo();

        Long produtosSemPrecoCusto =
                produtoRepository.contarProdutosSemPrecoCusto();

        BigDecimal valorTotalEstoque =
                produtoRepository.calcularValorTotalEstoque();

        return new RelatorioEstoqueResponse(
                totalProdutos,
                produtosEstoqueBaixo,
                produtosSemPrecoCusto,
                valorTotalEstoque
        );
    }

    public byte[] exportarRelatorioEstoque() {

        List<Produto> produtos = produtoRepository.findAll()
                .stream()
                .filter(produto -> Boolean.TRUE.equals(produto.getAtivo()))
                .toList();

        try (Workbook workbook = new XSSFWorkbook();
             ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {

            Sheet sheet = workbook.createSheet("Relatório de Estoque");

            Row cabecalho = sheet.createRow(0);

            String[] colunas = {
                    "ID",
                    "Produto",
                    "Categoria",
                    "Preço de Custo",
                    "Preço de Custo Cadastrado?",
                    "Estoque Atual",
                    "Estoque Mínimo",
                    "Situação",
                    "Valor em Estoque"
            };

            for (int i = 0; i < colunas.length; i++) {
                cabecalho.createCell(i).setCellValue(colunas[i]);

            }

            int numeroLinha = 1;

            for (Produto produto : produtos) {

                Row linha = sheet.createRow(numeroLinha++);

                BigDecimal precoCusto = produto.getPrecoCusto() != null
                        ? produto.getPrecoCusto()
                        : BigDecimal.ZERO;

                BigDecimal valorEstoque = precoCusto.multiply(
                        BigDecimal.valueOf(produto.getQuantidadeEstoque())
                );

                String situacao = produto.getQuantidadeEstoque()
                        <= produto.getEstoqueMinimo()
                        ? "ESTOQUE BAIXO"
                        : "ESTOQUE NORMAL";

                linha.createCell(0).setCellValue(produto.getId());
                linha.createCell(1).setCellValue(produto.getNome());
                linha.createCell(2).setCellValue(
                        produto.getCategoria() != null
                                ? produto.getCategoria()
                                : ""
                );
                linha.createCell(3).setCellValue(precoCusto.doubleValue());

                linha.createCell(4).setCellValue(
                        produto.getPrecoCusto() != null ? "SIM" : "NÃO"
                );

                linha.createCell(5).setCellValue(produto.getQuantidadeEstoque());
                linha.createCell(6).setCellValue(produto.getEstoqueMinimo());
                linha.createCell(7).setCellValue(situacao);
                linha.createCell(8).setCellValue(valorEstoque.doubleValue());
            }

            for (int i = 0; i < colunas.length; i++) {
                sheet.autoSizeColumn(i);
            }

            workbook.write(outputStream);

            return outputStream.toByteArray();

        } catch (IOException e) {
            throw new RuntimeException("Erro ao gerar relatório de estoque.", e);
        }
    }

    public Produto salvarImagem(Long id, MultipartFile arquivo) {

        Produto produto = buscarPorId(id);

        if (arquivo == null || arquivo.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Selecione uma imagem."
            );
        }

        if (arquivo.getSize() > 5 * 1024 * 1024) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "A imagem deve ter no máximo 5 MB."
            );
        }

        String tipo = arquivo.getContentType();

        String extensao;

        if ("image/jpeg".equals(tipo)) {
            extensao = ".jpg";
        } else if ("image/png".equals(tipo)) {
            extensao = ".png";
        } else {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Formato permitido: JPG ou PNG."
            );
        }

        try {
            BufferedImage imagem;
            try (var input = arquivo.getInputStream()) {
                imagem = ImageIO.read(input);
            }
            if (imagem == null) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "O arquivo enviado não é uma imagem válida."
                );
            }

            long pixels = (long) imagem.getWidth() * imagem.getHeight();
            if (pixels > MAX_IMAGE_PIXELS) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "A imagem possui dimensões acima do limite permitido."
                );
            }

            Path pasta = pastaUploads();

            Files.createDirectories(pasta);

            String nomeArquivo = UUID.randomUUID() + extensao;

            Path destino = pasta.resolve(nomeArquivo).normalize();

            try (var input = arquivo.getInputStream()) {
                Files.copy(input, destino, StandardCopyOption.REPLACE_EXISTING);
            }

            String imagemAnterior = produto.getImagemUrl();

            produto.setImagemUrl("/uploads/" + nomeArquivo);

            Produto produtoSalvo = produtoRepository.save(produto);

// Remove a imagem anterior somente depois de salvar a nova.
            if (imagemAnterior != null && !imagemAnterior.isBlank()) {
                try {
                    Path pastaUploads = pastaUploads();

                    String nomeAnterior = Path.of(imagemAnterior).getFileName().toString();

                    Path arquivoAnterior = pastaUploads.resolve(nomeAnterior).normalize();

                    if (arquivoAnterior.startsWith(pastaUploads)) {
                        Files.deleteIfExists(arquivoAnterior);
                    }

                } catch (IOException e) {
                    // A nova imagem já foi salva. Não interrompe a operação.
                }
            }

            return produtoSalvo;

        } catch (IOException e) {
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Erro ao salvar a imagem."
            );
        }
    }

    public Produto removerImagem(Long id) {

        Produto produto = buscarPorId(id);

        String imagemAtual = produto.getImagemUrl();

        if (imagemAtual == null || imagemAtual.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Este produto não possui imagem cadastrada."
            );
        }

        produto.setImagemUrl(null);

        Produto produtoSalvo = produtoRepository.save(produto);

        try {
            Path pastaUploads = pastaUploads();

            String nomeArquivo = Path.of(imagemAtual)
                    .getFileName()
                    .toString();

            Path arquivo = pastaUploads.resolve(nomeArquivo).normalize();

            if (arquivo.startsWith(pastaUploads)) {
                Files.deleteIfExists(arquivo);
            }

        } catch (IOException e) {
            // A imagem foi removida do produto.
        }

        return produtoSalvo;
    }

    private Path pastaUploads() {
        return Path.of(uploadDir).toAbsolutePath().normalize();
    }
}
