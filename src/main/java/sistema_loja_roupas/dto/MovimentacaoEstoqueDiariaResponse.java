
package sistema_loja_roupas.dto;

import java.time.LocalDate;

public class MovimentacaoEstoqueDiariaResponse {

    private LocalDate data;
    private Long totalEntradas;
    private Long totalSaidas;
    private Long totalVendas;
    private Long totalCancelamentos;
    private Long saldoLiquido;

    public MovimentacaoEstoqueDiariaResponse(
            LocalDate data,
            Long totalEntradas,
            Long totalSaidas,
            Long totalVendas,
            Long totalCancelamentos) {

        this.data = data;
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

    public LocalDate getData() {
        return data;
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
