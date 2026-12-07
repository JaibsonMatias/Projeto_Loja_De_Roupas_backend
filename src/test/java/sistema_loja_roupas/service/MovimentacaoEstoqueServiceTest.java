package sistema_loja_roupas.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;
import sistema_loja_roupas.dto.MovimentacaoEstoqueRequest;
import sistema_loja_roupas.entity.MovimentacaoEstoque;
import sistema_loja_roupas.entity.Produto;
import sistema_loja_roupas.entity.TipoMovimentacao;
import sistema_loja_roupas.repository.MovimentacaoEstoqueRepository;
import sistema_loja_roupas.repository.ProdutoRepository;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MovimentacaoEstoqueServiceTest {

    @Mock
    private MovimentacaoEstoqueRepository movimentacaoRepository;

    @Mock
    private ProdutoRepository produtoRepository;

    @InjectMocks
    private MovimentacaoEstoqueService movimentacaoService;

    private Produto produto;

    @BeforeEach
    void configurarProduto() {
        produto = new Produto();
        produto.setNome("Produto para teste");
        produto.setQuantidadeEstoque(10);
        produto.setAtivo(true);
        ReflectionTestUtils.setField(produto, "id", 7L);
        when(produtoRepository.buscarPorIdComBloqueio(7L)).thenReturn(Optional.of(produto));
    }

    @Test
    void deveRegistrarEntradaEAtualizarEstoque() {
        MovimentacaoEstoqueRequest request = solicitar("ENTRADA", 5);

        when(movimentacaoRepository.save(any(MovimentacaoEstoque.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        MovimentacaoEstoque resultado =
                movimentacaoService.registrarMovimentacao(request);

        assertEquals(15, produto.getQuantidadeEstoque());
        assertEquals(TipoMovimentacao.ENTRADA, resultado.getTipo());
        assertEquals(10, resultado.getEstoqueAnterior());
        assertEquals(15, resultado.getEstoquePosterior());
        verify(produtoRepository).save(produto);
        verify(movimentacaoRepository).save(any(MovimentacaoEstoque.class));
    }

    @Test
    void deveRegistrarSaidaEAtualizarEstoque() {
        MovimentacaoEstoqueRequest request = solicitar("SAIDA", 4);

        when(movimentacaoRepository.save(any(MovimentacaoEstoque.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        MovimentacaoEstoque resultado =
                movimentacaoService.registrarMovimentacao(request);

        assertEquals(6, produto.getQuantidadeEstoque());
        assertEquals(10, resultado.getEstoqueAnterior());
        assertEquals(6, resultado.getEstoquePosterior());
    }

    @Test
    void naoDevePermitirSaidaMaiorQueEstoqueDisponivel() {
        MovimentacaoEstoqueRequest request = solicitar("SAIDA", 11);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> movimentacaoService.registrarMovimentacao(request)
        );

        assertEquals(409, exception.getStatusCode().value());
        assertEquals(10, produto.getQuantidadeEstoque());
        verify(produtoRepository, never()).save(any(Produto.class));
        verify(movimentacaoRepository, never()).save(any(MovimentacaoEstoque.class));
    }

    @Test
    void naoDevePermitirMovimentacaoManualDeTipoVenda() {
        MovimentacaoEstoqueRequest request = solicitar("VENDA", 2);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> movimentacaoService.registrarMovimentacao(request)
        );

        assertEquals(400, exception.getStatusCode().value());
        verify(produtoRepository, never()).save(any(Produto.class));
        verify(movimentacaoRepository, never()).save(any(MovimentacaoEstoque.class));
    }

    @Test
    void naoDeveMovimentarProdutoInativo() {
        produto.setAtivo(false);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> movimentacaoService.registrarMovimentacao(
                        solicitar("ENTRADA", 2)
                )
        );

        assertEquals(409, exception.getStatusCode().value());
        verify(produtoRepository, never()).save(any(Produto.class));
    }

    @Test
    void naoDevePermitirEntradaQueUltrapasseLimiteDoEstoque() {
        produto.setQuantidadeEstoque(Integer.MAX_VALUE - 2);
        MovimentacaoEstoqueRequest request = solicitar("ENTRADA", 3);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> movimentacaoService.registrarMovimentacao(request)
        );

        assertEquals(409, exception.getStatusCode().value());
        assertEquals(Integer.MAX_VALUE - 2, produto.getQuantidadeEstoque());
        verify(produtoRepository, never()).save(any(Produto.class));
        verify(movimentacaoRepository, never()).save(any(MovimentacaoEstoque.class));
    }

    private MovimentacaoEstoqueRequest solicitar(String tipo, int quantidade) {
        MovimentacaoEstoqueRequest request = new MovimentacaoEstoqueRequest();
        request.setProdutoId(7L);
        request.setTipo(tipo);
        request.setQuantidade(quantidade);
        request.setMotivo("  Ajuste de estoque  ");
        request.setResponsavel("  Teste  ");
        return request;
    }
}
