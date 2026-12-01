
package sistema_loja_roupas.controller;

import sistema_loja_roupas.entity.Marca;
import sistema_loja_roupas.service.MarcaService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/marcas")
@CrossOrigin(origins = "http://localhost:3000")
public class MarcaController {

    private final MarcaService marcaService;

    public MarcaController(MarcaService marcaService) {
        this.marcaService = marcaService;
    }

    @GetMapping
    public List<Marca> listarTodas() {
        return marcaService.listarTodas();
    }

    @GetMapping("/{id}")
    public Marca buscarPorId(@PathVariable Long id) {
        return marcaService.buscarPorId(id);
    }

    @PostMapping
    public Marca cadastrar(@RequestBody Marca marca) {
        return marcaService.salvar(marca);
    }

    @DeleteMapping("/{id}")
    public void excluir(@PathVariable Long id) {
        marcaService.excluir(id);
    }
}
