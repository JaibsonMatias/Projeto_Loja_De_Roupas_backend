package sistema_loja_roupas.dto;

public class ProdutoEstoqueResponse {

    private Long id;
    private String nome;
    private Integer quantidadeEstoque;
    private Integer estoqueMinimo;
    private String situacaoEstoque;

    public ProdutoEstoqueResponse(
            Long id,
            String nome,
            Integer quantidadeEstoque,
            Integer estoqueMinimo,
            String situacaoEstoque) {

        this.id = id;
        this.nome = nome;
        this.quantidadeEstoque = quantidadeEstoque;
        this.estoqueMinimo = estoqueMinimo;
        this.situacaoEstoque = situacaoEstoque;
    }

    public Long getId() {
        return id;
    }

    public String getNome() {
        return nome;
    }

    public Integer getQuantidadeEstoque() {
        return quantidadeEstoque;
    }

    public Integer getEstoqueMinimo() {
        return estoqueMinimo;
    }

    public String getSituacaoEstoque() {
        return situacaoEstoque;
    }
}