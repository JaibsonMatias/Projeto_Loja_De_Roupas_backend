package sistema_loja_roupas.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import sistema_loja_roupas.repository.ProdutoRepository;
import sistema_loja_roupas.repository.VendaRepository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PaginacaoControllerTest {

    @Mock
    private ProdutoRepository produtoRepository;

    @Mock
    private VendaRepository vendaRepository;

    private PaginacaoController controller;

    @BeforeEach
    void configurarController() {
        controller = new PaginacaoController(produtoRepository, vendaRepository);
    }

    @Test
    void normalizaPaginaNegativaELimitaTamanhoMaximo() {
        when(produtoRepository.findAll(any(Pageable.class))).thenReturn(Page.empty());

        controller.listarProdutos(-3, 500);

        ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
        verify(produtoRepository).findAll(pageableCaptor.capture());

        Pageable pageable = pageableCaptor.getValue();
        assertEquals(0, pageable.getPageNumber());
        assertEquals(100, pageable.getPageSize());
        assertEquals(Sort.Direction.DESC, pageable.getSort().getOrderFor("id").getDirection());
    }

    @Test
    void limitaTamanhoMinimoDaPagina() {
        when(produtoRepository.findAll(any(Pageable.class))).thenReturn(Page.empty());

        controller.listarProdutos(0, 0);

        ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
        verify(produtoRepository).findAll(pageableCaptor.capture());

        assertEquals(1, pageableCaptor.getValue().getPageSize());
    }

    @Test
    void ordenaVendasPorDataEIdParaEvitarEmpatesInstaveis() {
        when(vendaRepository.findAll(any(Pageable.class))).thenReturn(Page.empty());

        controller.listarVendas(2, 25);

        ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
        verify(vendaRepository).findAll(pageableCaptor.capture());

        Pageable pageable = pageableCaptor.getValue();
        assertEquals(2, pageable.getPageNumber());
        assertEquals(25, pageable.getPageSize());
        assertNotNull(pageable.getSort().getOrderFor("dataVenda"));
        assertNotNull(pageable.getSort().getOrderFor("id"));
        assertEquals(Sort.Direction.DESC, pageable.getSort().getOrderFor("dataVenda").getDirection());
        assertEquals(Sort.Direction.DESC, pageable.getSort().getOrderFor("id").getDirection());
    }
}
