package sistema_loja_roupas.dto;

import java.math.BigDecimal;
import java.util.List;

public record RelatorioGerencialDTO(
        BigDecimal totalVendido,
        Long quantidadeVendas,
        BigDecimal ticketMedio,
        List<ProdutoMaisVendidoDTO> produtosMaisVendidos,
        List<CategoriaMaisVendidaDTO> categoriasComMaiorFaturamento
) {
}
