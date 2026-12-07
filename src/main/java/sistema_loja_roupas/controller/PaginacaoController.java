package sistema_loja_roupas.controller;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import sistema_loja_roupas.entity.Produto;
import sistema_loja_roupas.entity.Venda;
import sistema_loja_roupas.repository.ProdutoRepository;
import sistema_loja_roupas.repository.VendaRepository;

@RestController
@RequestMapping
public class PaginacaoController {

    private final ProdutoRepository produtoRepository;
    private final VendaRepository vendaRepository;

    public PaginacaoController(
            ProdutoRepository produtoRepository,
            VendaRepository vendaRepository) {
        this.produtoRepository = produtoRepository;
        this.vendaRepository = vendaRepository;
    }

    @GetMapping("/produtos/pagina")
    public Page<Produto> listarProdutos(
            @RequestParam(defaultValue = "0") int pagina,
            @RequestParam(defaultValue = "20") int tamanho) {
        return produtoRepository.findAll(pageRequest(pagina, tamanho, "id"));
    }

    @GetMapping("/vendas/pagina")
    public Page<Venda> listarVendas(
            @RequestParam(defaultValue = "0") int pagina,
            @RequestParam(defaultValue = "20") int tamanho) {
        return vendaRepository.findAll(pageRequest(pagina, tamanho, "dataVenda"));
    }

    private PageRequest pageRequest(int pagina, int tamanho, String campoOrdenacao) {
        int paginaSegura = Math.max(0, pagina);
        int tamanhoSeguro = Math.min(Math.max(1, tamanho), 100);
        Sort ordenacao = Sort.by(Sort.Direction.DESC, campoOrdenacao);
        if (!"id".equals(campoOrdenacao)) {
            ordenacao = ordenacao.and(Sort.by(Sort.Direction.DESC, "id"));
        }

        return PageRequest.of(
                paginaSegura,
                tamanhoSeguro,
                ordenacao
        );
    }
}
