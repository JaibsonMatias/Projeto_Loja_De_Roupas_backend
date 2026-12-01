
package sistema_loja_roupas.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public class FaturamentoDiarioDTO {

    private LocalDate data;
    private BigDecimal faturamento;

    public FaturamentoDiarioDTO(
            LocalDate data,
            BigDecimal faturamento
    ) {
        this.data = data;
        this.faturamento = faturamento;
    }

    public LocalDate getData() {
        return data;
    }

    public BigDecimal getFaturamento() {
        return faturamento;
    }
}

