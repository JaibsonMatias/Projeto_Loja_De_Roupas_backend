
package sistema_loja_roupas.service;

import sistema_loja_roupas.entity.Marca;
import sistema_loja_roupas.repository.MarcaRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class MarcaService {

    private final MarcaRepository marcaRepository;

    public MarcaService(MarcaRepository marcaRepository) {
        this.marcaRepository = marcaRepository;
    }

    public List<Marca> listarTodas() {
        return marcaRepository.findAll();
    }

    public Marca buscarPorId(Long id) {
        return marcaRepository.findById(id)
                .orElseThrow(() ->
                        new RuntimeException("Marca não encontrada"));
    }

    public Marca salvar(Marca marca) {

        if (marcaRepository
                .findByNomeIgnoreCase(marca.getNome())
                .isPresent()) {
            throw new RuntimeException("Essa marca já está cadastrada");
        }

        return marcaRepository.save(marca);
    }

    public void excluir(Long id) {
        Marca marca = buscarPorId(id);
        marcaRepository.delete(marca);
    }
}
