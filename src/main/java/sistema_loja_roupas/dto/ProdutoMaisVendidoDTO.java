
package sistema_loja_roupas.dto;

import java.math.BigDecimal;

public record ProdutoMaisVendidoDTO(
        Integer posicao,
        Long produtoId,
        String nomeProduto,
        Long quantidadeVendida,
        BigDecimal valorTotalVendido,
        BigDecimal percentualParticipacao
) {
}


