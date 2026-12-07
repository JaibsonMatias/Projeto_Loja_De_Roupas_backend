package sistema_loja_roupas.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.web.server.ResponseStatusException;
import sistema_loja_roupas.dto.ItemVendaRequest;
import sistema_loja_roupas.dto.VendaRequest;
import sistema_loja_roupas.entity.Cliente;
import sistema_loja_roupas.entity.ItemVenda;
import sistema_loja_roupas.entity.Produto;
import sistema_loja_roupas.entity.TipoMovimentacao;
import sistema_loja_roupas.entity.Venda;
import sistema_loja_roupas.repository.ClienteRepository;
import sistema_loja_roupas.repository.ItemVendaRepository;
import sistema_loja_roupas.repository.MovimentacaoEstoqueRepository;
import sistema_loja_roupas.repository.ProdutoRepository;
import sistema_loja_roupas.repository.VendaRepository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;
import static org.mockito.ArgumentMatchers.eq;

@ExtendWith(MockitoExtension.class)
class VendaServiceTest {

    @Mock
    private ClienteRepository clienteRepository;

    @Mock
    private ProdutoRepository produtoRepository;

    @Mock
    private VendaRepository vendaRepository;

    @Mock
    private ItemVendaRepository itemVendaRepository;

    @Mock
    private MovimentacaoEstoqueRepository movimentacaoEstoqueRepository;

    @InjectMocks
    private VendaService vendaService;

    private Cliente cliente;
    private Produto produto;

    @BeforeEach
    void configurarDados() {
        cliente = new Cliente();
        produto = new Produto();
        produto.setNome("Camiseta de teste");
        produto.setPreco(new BigDecimal("49.90"));
        produto.setQuantidadeEstoque(10);
        produto.setAtivo(true);
        ReflectionTestUtils.setField(produto, "id", 7L);
    }

    @Test
    void deveCriarVendaCalcularTotalEBaixarEstoque() {
        when(clienteRepository.findById(1L)).thenReturn(Optional.of(cliente));
        when(produtoRepository.buscarPorIdComBloqueio(7L)).thenReturn(Optional.of(produto));
        when(vendaRepository.save(any(Venda.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Venda venda = vendaService.criarVenda(solicitarVenda(2));

        assertEquals("FINALIZADA", venda.getStatus());
        assertEquals(new BigDecimal("99.80"), venda.getTotal());
        assertEquals(8, produto.getQuantidadeEstoque());
        verify(itemVendaRepository).saveAll(anyList());
        verify(movimentacaoEstoqueRepository).saveAll(anyList());
    }

    @Test
    void naoDeveCriarVendaQuandoEstoqueForInsuficiente() {
        produto.setQuantidadeEstoque(1);
        when(clienteRepository.findById(1L)).thenReturn(Optional.of(cliente));
        when(produtoRepository.buscarPorIdComBloqueio(7L)).thenReturn(Optional.of(produto));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> vendaService.criarVenda(solicitarVenda(2))
        );

        assertEquals(409, exception.getStatusCode().value());
        assertEquals(1, produto.getQuantidadeEstoque());
        verify(vendaRepository, never()).save(any(Venda.class));
        verify(itemVendaRepository, never()).saveAll(anyList());
    }

    @Test
    void naoDeveVenderProdutoInativo() {
        produto.setAtivo(false);
        when(clienteRepository.findById(1L)).thenReturn(Optional.of(cliente));
        when(produtoRepository.buscarPorIdComBloqueio(7L)).thenReturn(Optional.of(produto));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> vendaService.criarVenda(solicitarVenda(1))
        );

        assertEquals(409, exception.getStatusCode().value());
        verify(vendaRepository, never()).save(any(Venda.class));
    }

    @Test
    void deveCancelarVendaDevolverEstoqueERegistrarMovimentacao() {
        Venda venda = new Venda();
        venda.setStatus("FINALIZADA");

        ItemVenda item = new ItemVenda();
        item.setProduto(produto);
        item.setQuantidade(3);

        when(vendaRepository.buscarPorIdComBloqueio(15L)).thenReturn(Optional.of(venda));
        when(itemVendaRepository.findByVendaId(15L)).thenReturn(List.of(item));
        when(produtoRepository.buscarPorIdComBloqueio(7L)).thenReturn(Optional.of(produto));
        when(vendaRepository.save(any(Venda.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Venda resultado = vendaService.cancelarVenda(15L);

        assertEquals("CANCELADA", resultado.getStatus());
        assertEquals(13, produto.getQuantidadeEstoque());
        verify(movimentacaoEstoqueRepository).save(any());
        verify(vendaRepository).buscarPorIdComBloqueio(15L);
        verify(produtoRepository).buscarPorIdsComBloqueioOrdenados(List.of(7L));
    }

    @Test
    void naoDeveCancelarVendaQuandoDevolucaoExcederLimiteDeEstoque() {
        Venda venda = new Venda();
        venda.setStatus("FINALIZADA");
        produto.setQuantidadeEstoque(Integer.MAX_VALUE - 2);

        ItemVenda item = new ItemVenda();
        item.setProduto(produto);
        item.setQuantidade(3);

        when(vendaRepository.buscarPorIdComBloqueio(15L)).thenReturn(Optional.of(venda));
        when(itemVendaRepository.findByVendaId(15L)).thenReturn(List.of(item));
        when(produtoRepository.buscarPorIdComBloqueio(7L)).thenReturn(Optional.of(produto));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> vendaService.cancelarVenda(15L)
        );

        assertEquals(409, exception.getStatusCode().value());
        assertEquals(Integer.MAX_VALUE - 2, produto.getQuantidadeEstoque());
        assertEquals("FINALIZADA", venda.getStatus());
        verify(produtoRepository, never()).save(any(Produto.class));
        verify(movimentacaoEstoqueRepository, never()).save(any());
        verify(vendaRepository, never()).save(any(Venda.class));
    }

    @Test
    void naoDeveCancelarVendaMaisDeUmaVez() {
        Venda venda = new Venda();
        venda.setStatus("CANCELADA");
        when(vendaRepository.buscarPorIdComBloqueio(15L)).thenReturn(Optional.of(venda));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> vendaService.cancelarVenda(15L)
        );

        assertEquals(409, exception.getStatusCode().value());
        verify(itemVendaRepository, never()).findByVendaId(15L);
        verify(vendaRepository).buscarPorIdComBloqueio(15L);
        verify(produtoRepository, never()).buscarPorIdsComBloqueioOrdenados(anyList());
        verify(produtoRepository, never()).save(any(Produto.class));
    }

    @Test
    void deveBloquearProdutosDoCancelamentoEmOrdemCrescenteDeId() {
        Venda venda = new Venda();
        venda.setStatus("FINALIZADA");

        Produto produtoComIdMenor = new Produto();
        produtoComIdMenor.setNome("Produto menor");
        produtoComIdMenor.setQuantidadeEstoque(5);
        ReflectionTestUtils.setField(produtoComIdMenor, "id", 3L);

        Produto produtoComIdMaior = new Produto();
        produtoComIdMaior.setNome("Produto maior");
        produtoComIdMaior.setQuantidadeEstoque(8);
        ReflectionTestUtils.setField(produtoComIdMaior, "id", 7L);

        ItemVenda itemMaior = new ItemVenda();
        itemMaior.setProduto(produtoComIdMaior);
        itemMaior.setQuantidade(1);

        ItemVenda itemMenor = new ItemVenda();
        itemMenor.setProduto(produtoComIdMenor);
        itemMenor.setQuantidade(2);

        when(vendaRepository.buscarPorIdComBloqueio(15L)).thenReturn(Optional.of(venda));
        when(itemVendaRepository.findByVendaId(15L))
                .thenReturn(List.of(itemMaior, itemMenor));
        when(produtoRepository.buscarPorIdComBloqueio(7L))
                .thenReturn(Optional.of(produtoComIdMaior));
        when(produtoRepository.buscarPorIdComBloqueio(3L))
                .thenReturn(Optional.of(produtoComIdMenor));
        when(vendaRepository.save(any(Venda.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        vendaService.cancelarVenda(15L);

        verify(produtoRepository).buscarPorIdsComBloqueioOrdenados(List.of(3L, 7L));
    }

    @Test
    void naoDeveCriarVendaQuandoTotalExcederPrecisaoMonetariaDoBanco() {
        produto.setPreco(new BigDecimal("99999999.99"));
        produto.setQuantidadeEstoque(2);
        when(clienteRepository.findById(1L)).thenReturn(Optional.of(cliente));
        when(produtoRepository.buscarPorIdComBloqueio(7L)).thenReturn(Optional.of(produto));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> vendaService.criarVenda(solicitarVenda(2))
        );

        assertEquals(409, exception.getStatusCode().value());
        assertEquals(2, produto.getQuantidadeEstoque());
        verify(vendaRepository, never()).save(any(Venda.class));
        verify(itemVendaRepository, never()).saveAll(anyList());
        verify(movimentacaoEstoqueRepository, never()).saveAll(anyList());
    }

    @Test
    void naoDeveGerarResumoQuandoDataInicialForPosteriorADataFinal() {
        java.time.LocalDateTime inicio = java.time.LocalDateTime.of(2026, 12, 10, 0, 0);
        java.time.LocalDateTime fim = java.time.LocalDateTime.of(2026, 12, 1, 0, 0);

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> vendaService.gerarResumoVendas(inicio, fim)
        );

        assertEquals(
                "A data inicial não pode ser posterior à data final.",
                exception.getMessage()
        );
        verify(vendaRepository, never()).calcularResumoVendas(any(), any());
    }

    @Test
    void deveListarVendasPaginadasEmOrdemMaisRecente() {
        Venda venda = new Venda();
        Page<Venda> paginaEsperada = new PageImpl<>(List.of(venda));
        when(vendaRepository.findAll(any(PageRequest.class))).thenReturn(paginaEsperada);

        Page<Venda> resultado = vendaService.listarVendasPaginadas(1, 5);

        assertEquals(paginaEsperada, resultado);
        verify(vendaRepository).findAll(PageRequest.of(
                1,
                5,
                Sort.by(Sort.Direction.DESC, "dataVenda").and(Sort.by(Sort.Direction.DESC, "id"))
        ));
    }

    @Test
    void naoDeveAceitarNumeroDePaginaNegativo() {
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> vendaService.listarVendasPaginadas(-1, 10)
        );
        assertEquals("A página não pode ser negativa.", exception.getMessage());
        verify(vendaRepository, never()).findAll(any(PageRequest.class));
    }

    @Test
    void naoDeveAceitarTamanhoDePaginaForaDoLimite() {
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> vendaService.listarVendasPaginadas(0, 101)
        );
        assertEquals("O tamanho da página deve estar entre 1 e 100.", exception.getMessage());
        verify(vendaRepository, never()).findAll(any(PageRequest.class));
    }

    private VendaRequest solicitarVenda(int quantidade) {
        ItemVendaRequest item = new ItemVendaRequest();
        item.setProdutoId(7L);
        item.setQuantidade(quantidade);

        VendaRequest request = new VendaRequest();
        request.setClienteId(1L);
        request.setItens(List.of(item));
        return request;
    }
}
