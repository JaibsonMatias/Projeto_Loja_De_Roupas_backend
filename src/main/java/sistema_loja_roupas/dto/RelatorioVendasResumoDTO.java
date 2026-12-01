package sistema_loja_roupas.dto;

import java.math.BigDecimal;

public record RelatorioVendasResumoDTO(
        BigDecimal totalVendido,
        Long quantidadeVendas,
        BigDecimal ticketMedio
) {
}
