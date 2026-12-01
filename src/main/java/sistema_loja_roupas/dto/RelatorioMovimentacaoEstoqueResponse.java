
package sistema_loja_roupas.dto;

public class RelatorioMovimentacaoEstoqueResponse {

    private Long totalEntradas;
    private Long totalSaidas;
    private Long totalVendas;
    private Long totalCancelamentos;
    private Long totalMovimentacoes;
    private Long saldoLiquidoEstoque;

    public RelatorioMovimentacaoEstoqueResponse(
            Long totalEntradas,
            Long totalSaidas,
            Long totalVendas,
            Long totalCancelamentos,
            Long totalMovimentacoes,
            Long saldoLiquidoEstoque) {

        this.totalEntradas = totalEntradas;
        this.totalSaidas = totalSaidas;
        this.totalVendas = totalVendas;
        this.totalCancelamentos = totalCancelamentos;
        this.totalMovimentacoes = totalMovimentacoes;
        this.saldoLiquidoEstoque = saldoLiquidoEstoque;
    }

    public Long getTotalEntradas() {
        return totalEntradas;
    }

    public Long getTotalSaidas() {
        return totalSaidas;
    }

    public Long getTotalVendas() {
        return totalVendas;
    }

    public Long getTotalCancelamentos() {
        return totalCancelamentos;
    }

    public Long getTotalMovimentacoes() {
        return totalMovimentacoes;
    }

    public Long getSaldoLiquidoEstoque() {
        return saldoLiquidoEstoque;
    }
}
