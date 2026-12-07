package sistema_loja_roupas.auth;

import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RateLimitFilterTest {

    @Test
    void limitaRequisicoesPorClienteMesmoEmRotasDiferentes() throws Exception {
        RateLimitFilter filter = new RateLimitFilter();

        for (int i = 0; i < 120; i++) {
            MockHttpServletRequest request = request("192.0.2.10", "/produtos");
            MockHttpServletResponse response = new MockHttpServletResponse();

            filter.doFilter(request, response, passingChain());

            assertEquals(200, response.getStatus());
        }

        MockHttpServletRequest request = request("192.0.2.10", "/vendas");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, passingChain());

        assertEquals(429, response.getStatus());
        assertEquals("60", response.getHeader("Retry-After"));
    }

    @Test
    void mantemLimiteIndependenteParaOutroCliente() throws Exception {
        RateLimitFilter filter = new RateLimitFilter();

        for (int i = 0; i < 120; i++) {
            MockHttpServletRequest request = request("192.0.2.10", "/produtos");
            filter.doFilter(request, new MockHttpServletResponse(), passingChain());
        }

        MockHttpServletResponse response = new MockHttpServletResponse();
        filter.doFilter(request("192.0.2.11", "/produtos"), response, passingChain());

        assertEquals(200, response.getStatus());
    }

    @Test
    void naoLimitaRequisicoesPreflightCors() throws Exception {
        RateLimitFilter filter = new RateLimitFilter();

        for (int i = 0; i < 130; i++) {
            MockHttpServletRequest request = request("192.0.2.12", "/produtos");
            request.setMethod("OPTIONS");
            MockHttpServletResponse response = new MockHttpServletResponse();

            filter.doFilter(request, response, passingChain());

            assertEquals(200, response.getStatus());
        }

        MockHttpServletResponse response = new MockHttpServletResponse();
        filter.doFilter(request("192.0.2.12", "/produtos"), response, passingChain());

        assertEquals(200, response.getStatus());
    }

    @Test
    void naoLimitaVerificacoesDeSaude() throws Exception {
        RateLimitFilter filter = new RateLimitFilter();

        for (int i = 0; i < 130; i++) {
            MockHttpServletRequest request = request("192.0.2.13", "/actuator/health");
            MockHttpServletResponse response = new MockHttpServletResponse();

            filter.doFilter(request, response, passingChain());

            assertEquals(200, response.getStatus());
        }

        MockHttpServletResponse response = new MockHttpServletResponse();
        filter.doFilter(request("192.0.2.13", "/produtos"), response, passingChain());

        assertEquals(200, response.getStatus());
    }

    private MockHttpServletRequest request(String remoteAddress, String path) {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", path);
        request.setRemoteAddr(remoteAddress);
        return request;
    }

    private FilterChain passingChain() {
        return (request, response) -> {
        };
    }
}
