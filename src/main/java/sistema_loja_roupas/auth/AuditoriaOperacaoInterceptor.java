package sistema_loja_roupas.auth;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;
import sistema_loja_roupas.entity.AuditoriaOperacao;
import sistema_loja_roupas.repository.AuditoriaOperacaoRepository;

@Component
public class AuditoriaOperacaoInterceptor implements HandlerInterceptor {

    private static final Logger log =
            LoggerFactory.getLogger(AuditoriaOperacaoInterceptor.class);

    private final AuditoriaOperacaoRepository repository;

    public AuditoriaOperacaoInterceptor(AuditoriaOperacaoRepository repository) {
        this.repository = repository;
    }

    @Override
    public void afterCompletion(
            HttpServletRequest request,
            HttpServletResponse response,
            Object handler,
            Exception exception) {
        String metodo = request.getMethod();
        if ("GET".equals(metodo) || "HEAD".equals(metodo)
                || "OPTIONS".equals(metodo)
                || request.getRequestURI().startsWith("/auth/")) {
            return;
        }

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()
                || "anonymousUser".equals(authentication.getPrincipal())) {
            return;
        }

        try {
            repository.save(new AuditoriaOperacao(
                    authentication.getName(),
                    metodo,
                    request.getRequestURI(),
                    response.getStatus()
            ));
        } catch (RuntimeException auditFailure) {
            log.error("Não foi possível registrar a auditoria da operação {} {}",
                    metodo, request.getRequestURI(), auditFailure);
        }
    }
}
