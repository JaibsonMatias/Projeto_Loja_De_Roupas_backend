
package sistema_loja_roupas.controller;

import sistema_loja_roupas.entity.Fornecedor;
import sistema_loja_roupas.service.FornecedorService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/fornecedores")
public class FornecedorController {

    private final FornecedorService fornecedorService;

    public FornecedorController(FornecedorService fornecedorService) {
        this.fornecedorService = fornecedorService;
    }

    // Cadastrar fornecedor
    @PostMapping
    public ResponseEntity<Fornecedor> cadastrar(
            @Valid @RequestBody Fornecedor fornecedor) {

        Fornecedor novo = fornecedorService.cadastrar(fornecedor);

        return ResponseEntity.status(HttpStatus.CREATED).body(novo);
    }

    // Listar todos
    @GetMapping
    public ResponseEntity<List<Fornecedor>> listarTodos() {

        return ResponseEntity.ok(fornecedorService.listarTodos());
    }

    // Listar fornecedores ativos
    @GetMapping("/ativos")
    public ResponseEntity<List<Fornecedor>> listarAtivos() {

        return ResponseEntity.ok(fornecedorService.listarAtivos());
    }

    // Buscar por nome
    @GetMapping("/buscar")
    public ResponseEntity<List<Fornecedor>> buscarPorNome(
            @RequestParam String nome) {

        return ResponseEntity.ok(fornecedorService.buscarPorNome(nome));
    }

    // Buscar por ID
    @GetMapping("/{id}")
    public ResponseEntity<Fornecedor> buscarPorId(@PathVariable Long id) {

        return ResponseEntity.ok(fornecedorService.buscarPorId(id));
    }

    // Atualizar
    @PutMapping("/{id}")
    public ResponseEntity<Fornecedor> atualizar(
            @PathVariable Long id,
            @Valid @RequestBody Fornecedor fornecedor) {

        return ResponseEntity.ok(fornecedorService.atualizar(id, fornecedor));
    }

    // Inativar
    @PatchMapping("/{id}/inativar")
    public ResponseEntity<Fornecedor> inativar(@PathVariable Long id) {

        return ResponseEntity.ok(fornecedorService.inativar(id));
    }

    // Reativar
    @PatchMapping("/{id}/reativar")
    public ResponseEntity<Fornecedor> reativar(@PathVariable Long id) {

        return ResponseEntity.ok(fornecedorService.reativar(id));
    }

    // Excluir
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> excluir(@PathVariable Long id) {

        fornecedorService.excluir(id);

        return ResponseEntity.noContent().build();
    }
}
