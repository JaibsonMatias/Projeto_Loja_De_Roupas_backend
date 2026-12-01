
package sistema_loja_roupas.service;

import sistema_loja_roupas.entity.Cliente;
import sistema_loja_roupas.repository.ClienteRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class ClienteService {

    private final ClienteRepository clienteRepository;

    public ClienteService(ClienteRepository clienteRepository) {
        this.clienteRepository = clienteRepository;
    }

    // Cadastrar cliente
    public Cliente cadastrar(Cliente cliente) {
        cliente.setEmail(cliente.getEmail().trim().toLowerCase(java.util.Locale.ROOT));

        if (clienteRepository.existsByCpf(cliente.getCpf())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Já existe um cliente cadastrado com este CPF"
            );
        }

        if (clienteRepository.existsByEmailIgnoreCase(cliente.getEmail())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Já existe um cliente cadastrado com este e-mail"
            );
        }

        return clienteRepository.save(cliente);
    }

    // Listar todos os clientes
    public List<Cliente> listarTodos() {
        return clienteRepository.findAll();
    }

    // Buscar cliente por ID
    public Cliente buscarPorId(Long id) {
        return clienteRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Cliente não encontrado com o ID: " + id
                ));
    }

    // Atualizar cliente
    public Cliente atualizar(Long id, Cliente dados) {

        Cliente cliente = buscarPorId(id);

        boolean cpfEmUso = clienteRepository.existsByCpf(dados.getCpf());

        if (cpfEmUso && !cliente.getCpf().equals(dados.getCpf())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Já existe outro cliente cadastrado com este CPF"
            );
        }
        dados.setEmail(dados.getEmail().trim().toLowerCase(java.util.Locale.ROOT));

        boolean emailEmUso =
                clienteRepository.existsByEmailIgnoreCase(dados.getEmail());

        if (emailEmUso && !cliente.getEmail().equalsIgnoreCase(dados.getEmail())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Já existe outro cliente cadastrado com este e-mail"
            );
        }

        cliente.setNome(dados.getNome());
        cliente.setTelefone(dados.getTelefone());
        cliente.setEmail(dados.getEmail());
        cliente.setCpf(dados.getCpf());
        cliente.setEndereco(dados.getEndereco());

        return clienteRepository.save(cliente);
    }

    // Excluir cliente
    public void excluir(Long id) {
        Cliente cliente = buscarPorId(id);
        clienteRepository.delete(cliente);
    }
}

