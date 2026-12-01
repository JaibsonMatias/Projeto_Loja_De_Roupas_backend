
package sistema_loja_roupas.service;

import sistema_loja_roupas.entity.Categoria;
import sistema_loja_roupas.repository.CategoriaRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CategoriaService {

    private final CategoriaRepository categoriaRepository;

    public CategoriaService(CategoriaRepository categoriaRepository) {
        this.categoriaRepository = categoriaRepository;
    }

    public List<Categoria> listarTodas() {
        return categoriaRepository.findAll();
    }

    public Categoria buscarPorId(Long id) {
        return categoriaRepository.findById(id)
                .orElseThrow(() ->
                        new RuntimeException("Categoria não encontrada"));
    }

    public Categoria salvar(Categoria categoria) {

        if (categoriaRepository
                .findByNomeIgnoreCase(categoria.getNome())
                .isPresent()) {
            throw new RuntimeException("Essa categoria já está cadastrada");
        }

        return categoriaRepository.save(categoria);
    }

    public void excluir(Long id) {
        Categoria categoria = buscarPorId(id);
        categoriaRepository.delete(categoria);
    }
}
