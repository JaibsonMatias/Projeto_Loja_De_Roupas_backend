
package sistema_loja_roupas.repository;

import sistema_loja_roupas.entity.Cliente;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ClienteRepository extends JpaRepository<Cliente, Long> {

    boolean existsByCpf(String cpf);

    boolean existsByEmailIgnoreCase(String email);

}

