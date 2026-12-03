package sistema_loja_roupas.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import sistema_loja_roupas.repository.AuditoriaOperacaoRepository;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class AuditoriaOperacaoControllerTest {

    @Mock
    private AuditoriaOperacaoRepository repository;

    private MockMvc mockMvc;

    @BeforeEach
    void configurar() {
        mockMvc = MockMvcBuilders.standaloneSetup(
                new AuditoriaOperacaoController(repository)
        ).build();
        when(repository.findAll(any(Pageable.class))).thenAnswer(invocation -> {
            Pageable pageable = invocation.getArgument(0);
            return new PageImpl<>(List.of(), pageable, 0);
        });
    }

    @Test
    void deveAceitarParametrosPageESizeEnviadosPeloFrontend() throws Exception {
        mockMvc.perform(get("/auditoria")
                        .param("page", "2")
                        .param("size", "50"))
                .andExpect(status().isOk());

        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(repository).findAll(captor.capture());

        Pageable pageable = captor.getValue();
        assertEquals(2, pageable.getPageNumber());
        assertEquals(50, pageable.getPageSize());
        assertNotNull(pageable.getSort().getOrderFor("dataHora"));
        assertEquals(Sort.Direction.DESC,
                pageable.getSort().getOrderFor("dataHora").getDirection());
    }

    @Test
    void deveAplicarTamanhoMaximoDeCemRegistros() throws Exception {
        mockMvc.perform(get("/auditoria")
                        .param("page", "0")
                        .param("size", "500"))
                .andExpect(status().isOk());

        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(repository).findAll(captor.capture());
        assertEquals(100, captor.getValue().getPageSize());
    }

    @Test
    void deveUsarValoresPadraoQuandoParametrosNaoForemInformados() throws Exception {
        mockMvc.perform(get("/auditoria"))
                .andExpect(status().isOk());

        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(repository).findAll(captor.capture());
        assertEquals(0, captor.getValue().getPageNumber());
        assertEquals(20, captor.getValue().getPageSize());
    }
}
