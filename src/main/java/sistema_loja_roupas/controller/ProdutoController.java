package sistema_loja_roupas.controller;


import sistema_loja_roupas.entity.Produto;
import sistema_loja_roupas.service.ProdutoService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import org.springframework.data.domain.Page;
import sistema_loja_roupas.dto.ProdutoEstoqueResponse;
import sistema_loja_roupas.dto.RelatorioEstoqueResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.bind.annotation.RequestParam;


@RestController
@RequestMapping("/produtos")
public class ProdutoController {

    private final ProdutoService produtoService;

    public ProdutoController(ProdutoService produtoService) {
        this.produtoService = produtoService;
    }

    @PostMapping
    public ResponseEntity<Produto> cadastrar(
            @Valid @RequestBody Produto produto) {

        Produto salvo = produtoService.cadastrar(produto);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(salvo);
    }

    @GetMapping
    public List<Produto> listarTodos() {
        return produtoService.listarTodos();
    }

    @GetMapping("/pagina")
    public Page<Produto> listarPaginado(
            @RequestParam(defaultValue = "0") int pagina,
            @RequestParam(defaultValue = "20") int tamanho) {
        return produtoService.listarPaginado(pagina, tamanho);
    }

    @GetMapping("/estoque-baixo")
    public List<Produto> listarProdutosComEstoqueBaixo() {
        return produtoService.listarProdutosComEstoqueBaixo();
    }
    @GetMapping("/situacao-estoque")
    public List<ProdutoEstoqueResponse> listarSituacaoEstoque() {
        return produtoService.listarSituacaoEstoque();
    }

    @GetMapping("/{id}")
    public Produto buscarPorId(@PathVariable Long id) {
        return produtoService.buscarPorId(id);
    }

    @PutMapping("/{id}")
    public Produto atualizar(
            @PathVariable Long id,
            @Valid @RequestBody Produto produto) {

        return produtoService.atualizar(id, produto);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> excluir(@PathVariable Long id) {
        try {
            produtoService.excluir(id);
            return ResponseEntity.noContent().build();

        } catch (IllegalStateException e) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(e.getMessage());
        }
    }
    @PatchMapping("/{id}/inativar")
    public ResponseEntity<Produto> inativar(@PathVariable Long id) {
        Produto produto = produtoService.inativar(id);
        return ResponseEntity.ok(produto);
    }

    @PatchMapping("/{id}/reativar")
    public ResponseEntity<Produto> reativar(@PathVariable Long id) {
        Produto produto = produtoService.reativar(id);
        return ResponseEntity.ok(produto);
    }
    @GetMapping("/relatorio-estoque")
    public RelatorioEstoqueResponse gerarRelatorioEstoque() {
        return produtoService.gerarRelatorioEstoque();
    }
    @GetMapping("/relatorio-estoque/exportar")
    public ResponseEntity<byte[]> exportarRelatorioEstoque() {

        byte[] arquivo = produtoService.exportarRelatorioEstoque();

        return ResponseEntity.ok()
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=relatorio_estoque.xlsx"
                )
                .contentType(MediaType.parseMediaType(
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
                ))
                .body(arquivo);
    }
    @PostMapping("/{id}/imagem")
    public ResponseEntity<Produto> enviarImagem(
            @PathVariable Long id,
            @RequestParam("arquivo") MultipartFile arquivo) {

        Produto produto = produtoService.salvarImagem(id, arquivo);

        return ResponseEntity.ok(produto);
    }
    @DeleteMapping("/{id}/imagem")
    public ResponseEntity<Produto> removerImagem(@PathVariable Long id) {

        Produto produto = produtoService.removerImagem(id);

        return ResponseEntity.ok(produto);
    }
}

