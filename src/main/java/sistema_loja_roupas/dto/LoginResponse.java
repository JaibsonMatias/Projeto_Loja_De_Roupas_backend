package sistema_loja_roupas.dto;

public record LoginResponse(
        String token,
        String tokenType,
        long expiresInSeconds,
        String username
) {
}
