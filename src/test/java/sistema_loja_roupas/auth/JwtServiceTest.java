package sistema_loja_roupas.auth;

import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JwtServiceTest {
    @Test
    void geraEValidaTokenParaUsuario() {
        JwtService service = new JwtService(
                "uma-chave-local-com-pelo-menos-32-bytes-123456",
                3_600_000
        );
        UserDetails usuario = User.withUsername("admin")
                .password("{noop}senha")
                .roles("ADMIN")
                .build();

        String token = service.gerarToken(usuario);

        assertEquals("admin", service.extrairUsuario(token));
        assertTrue(service.tokenValido(token, usuario));
    }
}
