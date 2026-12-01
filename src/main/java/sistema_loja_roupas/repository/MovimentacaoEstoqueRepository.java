package sistema_loja_roupas.repository;

import sistema_loja_roupas.entity.MovimentacaoEstoque;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import sistema_loja_roupas.entity.TipoMovimentacao;
import java.time.LocalDateTime;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;


import java.util.List;

public interface MovimentacaoEstoqueRepository
        extends JpaRepository<MovimentacaoEstoque, Long>,
        JpaSpecificationExecutor<MovimentacaoEstoque> {

    List<MovimentacaoEstoque> findByProdutoIdOrderByDataMovimentacaoDesc(
            Long produtoId
    );

    List<MovimentacaoEstoque> findAllByOrderByDataMovimentacaoDesc();
    @Query("""
        SELECT COALESCE(SUM(m.quantidade), 0)
        FROM MovimentacaoEstoque m
        WHERE m.tipo = :tipo
        AND m.dataMovimentacao >= :dataInicio
        AND m.dataMovimentacao <= :dataFim
        """)
    Long somarQuantidadePorTipo(
            @Param("tipo") TipoMovimentacao tipo,
            @Param("dataInicio") LocalDateTime dataInicio,
            @Param("dataFim") LocalDateTime dataFim
    );
    @Query("""
        SELECT m
        FROM MovimentacaoEstoque m
        WHERE m.dataMovimentacao >= :dataInicio
        AND m.dataMovimentacao <= :dataFim
        ORDER BY m.dataMovimentacao ASC
        """)
    List<MovimentacaoEstoque> buscarMovimentacoesDoPeriodo(
            @Param("dataInicio") LocalDateTime dataInicio,
            @Param("dataFim") LocalDateTime dataFim
    );
    
}