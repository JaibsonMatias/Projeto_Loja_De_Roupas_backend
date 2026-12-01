package sistema_loja_roupas.repository;

import sistema_loja_roupas.entity.Produto;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface ProdutoRepository
        extends JpaRepository<Produto, Long> {

    boolean existsByCodigoBarras(String codigoBarras);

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