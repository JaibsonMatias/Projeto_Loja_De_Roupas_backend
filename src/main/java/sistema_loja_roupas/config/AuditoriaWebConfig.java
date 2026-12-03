package sistema_loja_roupas.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import sistema_loja_roupas.auth.AuditoriaOperacaoInterceptor;

@Configuration
public class AuditoriaWebConfig implements WebMvcConfigurer {

    private final AuditoriaOperacaoInterceptor interceptor;

    public AuditoriaWebConfig(AuditoriaOperacaoInterceptor interceptor) {
        this.interceptor = interceptor;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(interceptor);
    }
}
