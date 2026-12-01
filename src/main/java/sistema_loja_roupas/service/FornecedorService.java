
package sistema_loja_roupas.service;

import sistema_loja_roupas.entity.Fornecedor;
import sistema_loja_roupas.repository.FornecedorRepository;
import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class FornecedorService {

    private final FornecedorRepository fornecedorRepository;

    public FornecedorService(FornecedorRepository fornecedorRepository) {
        this.fornecedorRepository = fornecedorRepository;
    }

    // Cadastrar fornecedor
    public Fornecedor cadastrar(Fornecedor fornecedor) {

        validarCnpjDuplicado(fornecedor.getCnpj(), null);

        fornecedor.setAtivo(true);

        return fornecedorRepository.save(fornecedor);
    }

    // Listar todos os fornecedores
    public List<Fornecedor> listarTodos() {
        return fornecedorRepository.findAll();
    }

    // Listar fornecedores ativos
    public List<Fornecedor> listarAtivos() {
        return fornecedorRepository.findByAtivoTrue();
    }

    // Buscar fornecedor por ID
    public Fornecedor buscarPorId(Long id) {
        return fornecedorRepository.findById(id)
                .orElseThrow(() ->
                        new RuntimeException("Fornecedor não encontrado"));
    }

    // Buscar fornecedor por nome
    public List<Fornecedor> buscarPorNome(String nome) {
        return fornecedorRepository.findByNomeContainingIgnoreCase(nome);
    }

    // Atualizar fornecedor
    public Fornecedor atualizar(Long id, Fornecedor dados) {

        Fornecedor fornecedor = buscarPorId(id);

        validarCnpjDuplicado(dados.getCnpj(), id);

        fornecedor.setNome(dados.getNome());
        fornecedor.setCnpj(dados.getCnpj());
        fornecedor.setTelefone(dados.getTelefone());
        fornecedor.setEmail(dados.getEmail());
        fornecedor.setEndereco(dados.getEndereco());
        fornecedor.setCidade(dados.getCidade());
        fornecedor.setEstado(dados.getEstado());

        return fornecedorRepository.save(fornecedor);
    }

    // Inativar fornecedor
    public Fornecedor inativar(Long id) {

        Fornecedor fornecedor = buscarPorId(id);

        fornecedor.setAtivo(false);

        return fornecedorRepository.save(fornecedor);
    }

    // Reativar fornecedor
    public Fornecedor reativar(Long id) {

        Fornecedor fornecedor = buscarPorId(id);

        fornecedor.setAtivo(true);

        return fornecedorRepository.save(fornecedor);
    }

    // Excluir fornecedor
    public void excluir(Long id) {

        Fornecedor fornecedor = buscarPorId(id);

        fornecedorRepository.delete(fornecedor);
    }

    // Validar CNPJ duplicado
    private void validarCnpjDuplicado(String cnpj, Long idAtual) {

        if (cnpj == null || cnpj.isBlank()) {
            return;
        }

        fornecedorRepository.findByCnpj(cnpj)
                .ifPresent(existente -> {
                    if (!java.util.Objects.equals(existente.getId(), idAtual)) {
                        throw new ResponseStatusException(
                                HttpStatus.CONFLICT,
                                "Já existe um fornecedor cadastrado com este CNPJ"
                        );
                    }
                });
    }
}
