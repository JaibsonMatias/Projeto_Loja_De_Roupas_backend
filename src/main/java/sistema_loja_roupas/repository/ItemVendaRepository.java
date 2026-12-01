
package sistema_loja_roupas.repository;

import sistema_loja_roupas.entity.ItemVenda;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ItemVendaRepository extends JpaRepository<ItemVenda, Long> {

    List<ItemVenda> findByVendaId(Long vendaId);
    boolean existsByProdutoId(Long produtoId);
}
