package sistema_loja_roupas.auth;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import sistema_loja_roupas.entity.AuditoriaOperacao;
import sistema_loja_roupas.repository.AuditoriaOperacaoRepository;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class AuditoriaOperacaoInterceptorTest {

    @Mock
    private AuditoriaOperacaoRepository repository;

    @InjectMocks
    private AuditoriaOperacaoInterceptor interceptor;

    @AfterEach
    void limparContextoDeSeguranca() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void registraOperacaoDeEscritaComUsuarioRotaEMetadadosHttp() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(
                        "admin",
                        null,
                        List.of(new SimpleGrantedAuthority("ROLE_ADMIN"))
                )
        );
        MockHttpServletRequest request =
                new MockHttpServletRequest("POST", "/produtos");
        MockHttpServletResponse response = new MockHttpServletResponse();
        response.setStatus(201);

        interceptor.afterCompletion(request, response, new Object(), null);

        ArgumentCaptor<AuditoriaOperacao> captor =
                ArgumentCaptor.forClass(AuditoriaOperacao.class);
        verify(repository).save(captor.capture());
        AuditoriaOperacao registro = captor.getValue();

        assertThat(registro.getUsuario()).isEqualTo("admin");
        assertThat(registro.getMetodo()).isEqualTo("POST");
        assertThat(registro.getRecurso()).isEqualTo("/produtos");
        assertThat(registro.getStatusHttp()).isEqualTo(201);
        assertThat(registro.getDataHora()).isNotNull();
    }

    @Test
    void naoRegistraConsultasDeLeitura() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(
                        "admin",
                        null,
                        List.of(new SimpleGrantedAuthority("ROLE_ADMIN"))
                )
        );
        MockHttpServletRequest request =
                new MockHttpServletRequest("GET", "/produtos");
        MockHttpServletResponse response = new MockHttpServletResponse();

        interceptor.afterCompletion(request, response, new Object(), null);

        verify(repository, never()).save(org.mockito.ArgumentMatchers.any());
    }
}
