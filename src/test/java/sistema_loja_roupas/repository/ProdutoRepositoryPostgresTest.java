package sistema_loja_roupas.repository;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import sistema_loja_roupas.entity.Produto;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest(properties = {
        "spring.jpa.hibernate.ddl-auto=validate",
        "spring.flyway.enabled=true",
        "spring.flyway.baseline-on-migrate=false"
})
@Testcontainers
class ProdutoRepositoryPostgresTest {

    @Container
    static final PostgreSQLContainer<?> postgres =
            new PostgreSQLContainer<>("postgres:16-alpine");

    @DynamicPropertySource
    static void configurarBanco(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    @Autowired
    private ProdutoRepository produtoRepository;

    @Test
    void devePersistirProdutoEConsultarEstoqueBaixoNoPostgreSql() {
        Produto produto = new Produto();
        produto.setNome("Produto integração");
        produto.setPreco(new BigDecimal("79.90"));
        produto.setQuantidadeEstoque(2);
        produto.setEstoqueMinimo(5);
        produto.setCodigoBarras("7891234567890");
        produto.setAtivo(true);

        Produto salvo = produtoRepository.saveAndFlush(produto);

        assertThat(salvo.getId()).isNotNull();
        assertThat(produtoRepository.existsByCodigoBarras("7891234567890")).isTrue();
        assertThat(produtoRepository.buscarProdutosComEstoqueBaixo())
                .extracting(Produto::getCodigoBarras)
                .containsExactly("7891234567890");
    }
}
