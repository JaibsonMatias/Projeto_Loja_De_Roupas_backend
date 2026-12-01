package sistema_loja_roupas.repository;

import sistema_loja_roupas.entity.Fornecedor;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface FornecedorRepository extends JpaRepository<Fornecedor, Long> {

    List<Fornecedor> findByNomeContainingIgnoreCase(String nome);

    Optional<Fornecedor> findByCnpj(String cnpj);


    List<Fornecedor> findByAtivoTrue();

}