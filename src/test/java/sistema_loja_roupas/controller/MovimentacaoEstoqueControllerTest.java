package sistema_loja_roupas.controller;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import sistema_loja_roupas.service.MovimentacaoEstoqueService;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MovimentacaoEstoqueControllerTest {

    @Mock
    private MovimentacaoEstoqueService movimentacaoService;

    @InjectMocks
    private MovimentacaoEstoqueController controller;

    @Test
    void limitaTamanhoDaPaginaEAdicionaDesempatePorId() {
        when(movimentacaoService.listarPaginado(any(Pageable.class)))
                .thenReturn(Page.empty());

        controller.listarPaginado(PageRequest.of(
                2,
                250,
                Sort.by(Sort.Direction.DESC, "dataMovimentacao")
        ));

        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(movimentacaoService).listarPaginado(captor.capture());

        Pageable pageable = captor.getValue();
        assertEquals(2, pageable.getPageNumber());
        assertEquals(100, pageable.getPageSize());
        assertNotNull(pageable.getSort().getOrderFor("dataMovimentacao"));
        assertNotNull(pageable.getSort().getOrderFor("id"));
        assertEquals(Sort.Direction.DESC, pageable.getSort().getOrderFor("id").getDirection());
    }

    @Test
    void preservaOrdenacaoSolicitadaNaConsultaComFiltros() {
        when(movimentacaoService.buscarComFiltrosPaginado(
                any(), any(), any(), any(), any(Pageable.class)
        )).thenReturn(Page.empty());

        controller.buscarComFiltrosPaginado(
                null,
                null,
                null,
                null,
                PageRequest.of(0, 25, Sort.by(Sort.Direction.ASC, "tipo"))
        );

        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(movimentacaoService).buscarComFiltrosPaginado(
                any(), any(), any(), any(), captor.capture()
        );

        Pageable pageable = captor.getValue();
        assertEquals(25, pageable.getPageSize());
        assertEquals(Sort.Direction.ASC, pageable.getSort().getOrderFor("tipo").getDirection());
        assertNotNull(pageable.getSort().getOrderFor("id"));
    }
}
