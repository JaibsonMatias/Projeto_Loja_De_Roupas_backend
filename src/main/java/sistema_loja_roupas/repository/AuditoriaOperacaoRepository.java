package sistema_loja_roupas.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import sistema_loja_roupas.entity.AuditoriaOperacao;

public interface AuditoriaOperacaoRepository
        extends JpaRepository<AuditoriaOperacao, Long> {
}
