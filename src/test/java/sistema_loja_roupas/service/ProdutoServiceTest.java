package sistema_loja_roupas.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;
import sistema_loja_roupas.entity.Produto;
import sistema_loja_roupas.repository.CategoriaRepository;
import sistema_loja_roupas.repository.FornecedorRepository;
import sistema_loja_roupas.repository.ItemVendaRepository;
import sistema_loja_roupas.repository.MarcaRepository;
import sistema_loja_roupas.repository.ProdutoRepository;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProdutoServiceTest {

    @Mock
    private ItemVendaRepository itemVendaRepository;

    @Mock
    private ProdutoRepository produtoRepository;

    @Mock
    private CategoriaRepository categoriaRepository;

    @Mock
    private MarcaRepository marcaRepository;

    @Mock
    private FornecedorRepository fornecedorRepository;

    @InjectMocks
    private ProdutoService produtoService;

    private Produto produtoExistente;

    @BeforeEach
    void configurarProduto() {
        produtoExistente = new Produto();
        produtoExistente.setNome("Camiseta");
        produtoExistente.setCodigoBarras("ROUPA001");
        ReflectionTestUtils.setField(produtoExistente, "id", 10L);
    }


    @Test
    void deveImpedirExclusaoDeProdutoComHistoricoDeVendas() {
        when(produtoRepository.findById(10L)).thenReturn(Optional.of(produtoExistente));
        when(itemVendaRepository.existsByProdutoId(10L)).thenReturn(true);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> produtoService.excluir(10L)
        );

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        verify(produtoRepository, never()).delete(any(Produto.class));
    }

    @Test
    void deveRejeitarPrecoComMaisDeDuasCasasDecimais() {
        Produto dados = new Produto();
        dados.setPreco(new java.math.BigDecimal("12.345"));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> produtoService.cadastrar(dados)
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        verify(produtoRepository, never()).save(any(Produto.class));
    }

    @Test
    void deveRejeitarPrecoDeCustoAcimaDaPrecisaoDoBanco() {
        Produto dados = new Produto();
        dados.setPreco(new java.math.BigDecimal("12.50"));
        dados.setPrecoCusto(new java.math.BigDecimal("123456789.00"));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> produtoService.cadastrar(dados)
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        verify(produtoRepository, never()).save(any(Produto.class));
    }

    @Test
    void deveAceitarPrecoComDuasCasasDecimais() {
        Produto dados = new Produto();
        dados.setPreco(new java.math.BigDecimal("12.50"));
        when(produtoRepository.save(any(Produto.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Produto salvo = produtoService.cadastrar(dados);

        assertEquals(new java.math.BigDecimal("12.50"), salvo.getPreco());
        verify(produtoRepository).save(dados);
    }

    @Test
    void deveRejeitarCodigoDeBarrasJaUtilizadoPorOutroProduto() {
        Produto dados = new Produto();
        dados.setCodigoBarras("ROUPA002");
        when(produtoRepository.findById(10L)).thenReturn(Optional.of(produtoExistente));
        when(produtoRepository.existsByCodigoBarrasAndIdNot("ROUPA002", 10L))
                .thenReturn(true);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> produtoService.atualizar(10L, dados)
        );

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        verify(produtoRepository, never()).save(any(Produto.class));
    }

    @Test
    void devePermitirManterCodigoDeBarrasDoProprioProduto() {
        Produto dados = new Produto();
        dados.setNome("Camiseta atualizada");
        dados.setCodigoBarras("ROUPA001");
        when(produtoRepository.findById(10L)).thenReturn(Optional.of(produtoExistente));
        when(produtoRepository.existsByCodigoBarrasAndIdNot("ROUPA001", 10L))
                .thenReturn(false);
        when(produtoRepository.save(any(Produto.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Produto atualizado = produtoService.atualizar(10L, dados);

        assertSame(produtoExistente, atualizado);
        assertEquals("Camiseta atualizada", atualizado.getNome());
        assertEquals("ROUPA001", atualizado.getCodigoBarras());
        verify(produtoRepository).save(produtoExistente);
    }
}
