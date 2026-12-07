package sistema_loja_roupas.auth;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {
    private final JwtService jwtService;
    private final UserDetailsService userDetailsService;

    public JwtAuthenticationFilter(JwtService jwtService, UserDetailsService userDetailsService) {
        this.jwtService = jwtService;
        this.userDetailsService = userDetailsService;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {
        String authorization = request.getHeader("Authorization");
        System.out.println("===== DIAGNOSTICO JWT =====");
        System.out.println("ROTA: " + request.getRequestURI());
        System.out.println("METODO: " + request.getMethod());
        System.out.println("HEADER BEARER PRESENTE: "
                + (authorization != null && authorization.startsWith("Bearer ")));
        System.out.println("AUTHENTICATION ANTES: "
                + SecurityContextHolder.getContext().getAuthentication());
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            filterChain.doFilter(request, response);
            return;

        }
        System.out.println("AUTHENTICATION DEPOIS: "
                + SecurityContextHolder.getContext().getAuthentication());

        String token = authorization.substring(7);
        try {
            String username = jwtService.extrairUsuario(token);
            if (SecurityContextHolder.getContext().getAuthentication() == null) {
                UserDetails usuario = userDetailsService.loadUserByUsername(username);
                if (jwtService.tokenValido(token, usuario)) {
                    UsernamePasswordAuthenticationToken autenticacao =
                            new UsernamePasswordAuthenticationToken(
                                    usuario,
                                    null,
                                    usuario.getAuthorities()
                            );
                    autenticacao.setDetails(
                            new WebAuthenticationDetailsSource().buildDetails(request)
                    );
                    SecurityContextHolder.getContext().setAuthentication(autenticacao);
                }
            }
        } catch (RuntimeException ignored) {
            // Tokens inválidos seguem para o SecurityFilterChain e recebem 401.
        }

        filterChain.doFilter(request, response);
    }
}
