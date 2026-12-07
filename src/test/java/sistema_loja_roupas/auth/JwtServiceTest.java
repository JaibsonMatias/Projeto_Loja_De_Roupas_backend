package sistema_loja_roupas.auth;

import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JwtServiceTest {
    private static final String CHAVE_VALIDA =
            "uma-chave-local-com-pelo-menos-32-bytes-123456";

    private UserDetails usuario(String username) {
        return User.withUsername(username)
                .password("{noop}senha")
                .roles("ADMIN")
                .build();
    }

    @Test
    void geraEValidaTokenParaUsuario() {
        JwtService service = new JwtService(CHAVE_VALIDA, 3_600_000);
        UserDetails usuario = usuario("admin");

        String token = service.gerarToken(usuario);

        assertEquals("admin", service.extrairUsuario(token));
        assertTrue(service.tokenValido(token, usuario));
    }

    @Test
    void rejeitaTokenEmitidoParaOutroUsuario() {
        JwtService service = new JwtService(CHAVE_VALIDA, 3_600_000);
        String token = service.gerarToken(usuario("admin"));

        assertFalse(service.tokenValido(token, usuario("outro-admin")));
    }

    @Test
    void rejeitaTokenComAssinaturaAdulterada() {
        JwtService service = new JwtService(CHAVE_VALIDA, 3_600_000);
        String token = service.gerarToken(usuario("admin"));
        String[] partes = token.split("\\.");
        char primeiroCaractere = partes[2].charAt(0);
        partes[2] = (primeiroCaractere == 'a' ? "b" : "a")
                + partes[2].substring(1);
        String tokenAdulterado = String.join(".", partes);

        assertFalse(service.tokenValido(tokenAdulterado, usuario("admin")));
    }

    @Test
    void rejeitaChaveJwtMenorQueTrintaEDoisBytes() {
        assertThrows(IllegalStateException.class,
                () -> new JwtService("chave-fraca", 3_600_000));
    }

    @Test
    void rejeitaTempoDeExpiracaoNaoPositivo() {
        assertThrows(IllegalStateException.class,
                () -> new JwtService(CHAVE_VALIDA, 0));
        assertThrows(IllegalStateException.class,
                () -> new JwtService(CHAVE_VALIDA, -1));
    }
}
