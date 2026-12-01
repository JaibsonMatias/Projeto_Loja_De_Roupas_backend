package sistema_loja_roupas.dto;

import java.math.BigDecimal;


public class RelatorioEstoqueResponse {

    private Long totalProdutos;
    private Long produtosEstoqueBaixo;
    private BigDecimal valorTotalEstoque;
    private Long produtosSemPrecoCusto;

    public RelatorioEstoqueResponse(
            Long totalProdutos,
            Long produtosEstoqueBaixo,
            Long produtosSemPrecoCusto,
            BigDecimal valorTotalEstoque) {

        this.totalProdutos = totalProdutos;
        this.produtosEstoqueBaixo = produtosEstoqueBaixo;
        this.produtosSemPrecoCusto = produtosSemPrecoCusto;
        this.valorTotalEstoque = valorTotalEstoque;
    }

    public Long getTotalProdutos() {
        return totalProdutos;
    }

    public Long getProdutosEstoqueBaixo() {
        return produtosEstoqueBaixo;
    }

    public BigDecimal getValorTotalEstoque() {
        return valorTotalEstoque;
    }
    public Long getProdutosSemPrecoCusto() {
        return produtosSemPrecoCusto;
    }
}
