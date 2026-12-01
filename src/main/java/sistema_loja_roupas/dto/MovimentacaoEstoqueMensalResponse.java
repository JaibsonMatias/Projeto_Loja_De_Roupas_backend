package sistema_loja_roupas.dto;

import java.time.YearMonth;

public class MovimentacaoEstoqueMensalResponse {

    private YearMonth mes;
    private Long totalEntradas;
    private Long totalSaidas;
    private Long totalVendas;
    private Long totalCancelamentos;
    private Long saldoLiquido;

    public MovimentacaoEstoqueMensalResponse(
            YearMonth mes,
            Long totalEntradas,
            Long totalSaidas,
            Long totalVendas,
            Long totalCancelamentos) {

        this.mes = mes;
        this.totalEntradas = totalEntradas;
        this.totalSaidas = totalSaidas;
        this.totalVendas = totalVendas;
        this.totalCancelamentos = totalCancelamentos;

        this.saldoLiquido =
                totalEntradas
                        + totalCancelamentos
                        - totalSaidas
                        - totalVendas;
    }

    public YearMonth getMes() {
        return mes;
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

    public Long getSaldoLiquido() {
        return saldoLiquido;
    }
}