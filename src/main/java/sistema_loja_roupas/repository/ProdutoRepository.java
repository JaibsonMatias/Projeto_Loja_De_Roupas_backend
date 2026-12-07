package sistema_loja_roupas.repository;

import sistema_loja_roupas.entity.Produto;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.Lock;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;

public interface ProdutoRepository
        extends JpaRepository<Produto, Long> {

    boolean existsByCodigoBarras(String codigoBarras);

    boolean existsByCodigoBarrasAndIdNot(String codigoBarras, Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM Produto p WHERE p.id = :id")
    Optional<Produto> buscarPorIdComBloqueio(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM Produto p WHERE p.id IN :ids ORDER BY p.id ASC")
    List<Produto> buscarPorIdsComBloqueioOrdenados(@Param("ids") List<Long> ids);

    @Query("""
            SELECT p FROM Produto p
            WHERE p.quantidadeEstoque <= p.estoqueMinimo
            AND p.ativo = true
            ORDER BY p.quantidadeEstoque ASC
            """)
    List<Produto> buscarProdutosComEstoqueBaixo();

    @Query("""
        SELECT COUNT(p)
        FROM Produto p
        WHERE p.ativo = true
        """)
    Long contarProdutosAtivos();

    @Query("""
        SELECT COUNT(p)
        FROM Produto p
        WHERE p.quantidadeEstoque <= p.estoqueMinimo
        AND p.ativo = true
        """)
    Long contarProdutosComEstoqueBaixo();

    @Query("""
        SELECT COALESCE(SUM(p.precoCusto * p.quantidadeEstoque), 0)
        FROM Produto p
        WHERE p.ativo = true
        """)
    java.math.BigDecimal calcularValorTotalEstoque();

    @Query("""
        SELECT COUNT(p)
        FROM Produto p
        WHERE p.ativo = true
        AND p.precoCusto IS NULL
        """)
    Long contarProdutosSemPrecoCusto();
}
