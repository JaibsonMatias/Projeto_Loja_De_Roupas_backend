package sistema_loja_roupas.repository;

import sistema_loja_roupas.entity.Venda;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Lock;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.repository.query.Param;
import org.springframework.data.domain.Pageable;
import java.util.List;
import java.time.LocalDateTime;

public interface VendaRepository extends JpaRepository<Venda, Long>,
        JpaSpecificationExecutor<Venda> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT v FROM Venda v WHERE v.id = :id")
    Optional<Venda> buscarPorIdComBloqueio(@Param("id") Long id);

    @Query("""
    SELECT
        COALESCE(SUM(v.total), 0),
        COUNT(v)
    FROM Venda v
    WHERE v.status = 'FINALIZADA'
    AND v.dataVenda >= :dataInicio
    AND v.dataVenda <= :dataFim
""")
    java.util.List<Object[]> calcularResumoVendas(
            @Param("dataInicio") LocalDateTime dataInicio,
            @Param("dataFim") LocalDateTime dataFim
    );
    @Query("""
    SELECT
        p.id,
        p.nome,
        SUM(iv.quantidade),
        SUM(iv.precoUnitario * iv.quantidade)
    FROM ItemVenda iv
    JOIN iv.produto p
    JOIN iv.venda v
    WHERE v.status = 'FINALIZADA'
    AND v.dataVenda >= :dataInicio
    AND v.dataVenda <= :dataFim
    GROUP BY p.id, p.nome
    ORDER BY
        CASE WHEN :tipoOrdenacao = 'FATURAMENTO'
             THEN SUM(iv.precoUnitario * iv.quantidade) END DESC,
        CASE WHEN :tipoOrdenacao = 'QUANTIDADE'
             THEN SUM(iv.quantidade) END DESC
""")
    List<Object[]> buscarProdutosMaisVendidos(
            @Param("dataInicio") LocalDateTime dataInicio,
            @Param("dataFim") LocalDateTime dataFim,
            @Param("tipoOrdenacao") String tipoOrdenacao,
            Pageable pageable
    );
    @Query("""
    SELECT
        p.categoria,
        SUM(iv.quantidade),
        SUM(iv.precoUnitario * iv.quantidade)
    FROM ItemVenda iv
    JOIN iv.produto p
    JOIN iv.venda v
    WHERE v.status = 'FINALIZADA'
    AND v.dataVenda >= :dataInicio
    AND v.dataVenda <= :dataFim
    GROUP BY p.categoria
    ORDER BY SUM(iv.precoUnitario * iv.quantidade) DESC
""")
    List<Object[]> buscarVendasPorCategoria(
            @Param("dataInicio") LocalDateTime dataInicio,
            @Param("dataFim") LocalDateTime dataFim
    );
    @Query("""
        SELECT
            FUNCTION('DATE', v.dataVenda),
            SUM(v.total)
        FROM Venda v
        WHERE v.status = 'FINALIZADA'
        AND v.dataVenda >= :dataInicio
        AND v.dataVenda <= :dataFim
        GROUP BY FUNCTION('DATE', v.dataVenda)
        ORDER BY FUNCTION('DATE', v.dataVenda)
    """)
    List<Object[]> buscarFaturamentoPorDia(
            @Param("dataInicio") LocalDateTime dataInicio,
            @Param("dataFim") LocalDateTime dataFim
    );


}


