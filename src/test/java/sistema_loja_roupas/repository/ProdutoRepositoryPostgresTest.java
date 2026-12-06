package sistema_loja_roupas.repository;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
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

    @Test
    void deveConsultarProdutoComBloqueioPessimistaNoPostgreSql() {
        Produto produto = new Produto();
        produto.setNome("Produto bloqueado");
        produto.setPreco(new BigDecimal("29.90"));
        produto.setQuantidadeEstoque(4);
        produto.setEstoqueMinimo(1);
        produto.setCodigoBarras("7891234567999");
        produto.setAtivo(true);
        Produto salvo = produtoRepository.saveAndFlush(produto);

        assertThat(produtoRepository.buscarPorIdComBloqueio(salvo.getId()))
                .get()
                .extracting(Produto::getQuantidadeEstoque)
                .isEqualTo(4);
    }

    @Test
    void deveRetornarProdutosPaginadosComOrdenacaoEstavel() {
        for (int i = 1; i <= 3; i++) {
            Produto produto = new Produto();
            produto.setNome("Produto página " + i);
            produto.setPreco(new BigDecimal("10.00"));
            produto.setQuantidadeEstoque(10);
            produto.setEstoqueMinimo(2);
            produto.setCodigoBarras("789123456700" + i);
            produto.setAtivo(true);
            produtoRepository.save(produto);
        }
        produtoRepository.flush();

        Page<Produto> pagina = produtoRepository.findAll(PageRequest.of(
                0, 2, Sort.by(Sort.Direction.DESC, "id")
        ));

        assertThat(pagina.getContent()).hasSize(2);
        assertThat(pagina.getTotalElements()).isEqualTo(3);
        assertThat(pagina.getTotalPages()).isEqualTo(2);
        assertThat(pagina.getContent().get(0).getId())
                .isGreaterThan(pagina.getContent().get(1).getId());
    }
}
