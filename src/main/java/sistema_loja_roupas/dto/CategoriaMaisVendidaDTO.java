package sistema_loja_roupas.dto;

import java.math.BigDecimal;

public record CategoriaMaisVendidaDTO(
        Integer posicao,
        String categoria,
        Long quantidadeVendida,
        BigDecimal valorTotalVendido,
        BigDecimal percentualParticipacao
) {
}
