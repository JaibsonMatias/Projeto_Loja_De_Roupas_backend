package sistema_loja_roupas.exception;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.server.ResponseStatusException;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class GlobalExceptionHandlerTest {
    private GlobalExceptionHandler handler;
    private MockHttpServletRequest request;

    @BeforeEach
    void setUp() {
        handler = new GlobalExceptionHandler();
        request = new MockHttpServletRequest();
        request.setRequestURI("/produtos");
        request.setMethod("POST");
    }

    @Test
    void preservaStatusEReasonDeResponseStatusException() {
        var response = handler.handleResponseStatus(
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Produto não encontrado"),
                request);

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        assertEquals("Produto não encontrado", response.getBody().message());
        assertEquals("/produtos", response.getBody().path());
    }

    @Test
    void converteViolacaoDeIntegridadeEmConflitoSemDetalhesDoBanco() {
        var response = handler.handleDataIntegrity(
                new DataIntegrityViolationException("duplicate key: private_database_detail"),
                request);

        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        assertEquals("A operação viola uma regra de integridade dos dados.",
                response.getBody().message());
        assertFalse(response.getBody().message().contains("private_database_detail"));
    }

    @Test
    void naoExpoeDetalhesDeErroInterno() {
        var response = handler.handleUnexpected(
                new IllegalStateException("secret internal detail"),
                request);

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
        assertEquals("Ocorreu um erro interno. Tente novamente mais tarde.",
                response.getBody().message());
        assertFalse(response.getBody().message().contains("secret"));
    }

    @Test
    void converteArgumentoInvalidoEmBadRequest() {
        var response = handler.handleIllegalArgument(
                new IllegalArgumentException("A data inicial não pode ser posterior à data final."),
                request);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals("A data inicial não pode ser posterior à data final.",
                response.getBody().message());
        assertEquals("/produtos", response.getBody().path());
    }

    @Test
    void respostaIncluiInstanteCaminhoEMapaDeErros() {
        var response = handler.handleUnreadableBody(
                mock(org.springframework.http.converter.HttpMessageNotReadableException.class),
                request);

        assertNotNull(response.getBody().timestamp());
        assertEquals("/produtos", response.getBody().path());
        assertEquals(400, response.getBody().status());
        assertNotNull(response.getBody().validationErrors());
    }
}
