package sistema_loja_roupas.controller;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import sistema_loja_roupas.entity.AuditoriaOperacao;
import sistema_loja_roupas.repository.AuditoriaOperacaoRepository;

@RestController
@RequestMapping("/auditoria")
@PreAuthorize("hasRole('ADMIN')")
public class AuditoriaOperacaoController {

    private final AuditoriaOperacaoRepository repository;

    public AuditoriaOperacaoController(AuditoriaOperacaoRepository repository) {
        this.repository = repository;
    }

    @GetMapping
    public Page<AuditoriaOperacao> listar(
            @RequestParam(defaultValue = "0") int pagina,
            @RequestParam(defaultValue = "20") int tamanho) {
        int paginaSegura = Math.max(0, pagina);
        int tamanhoSeguro = Math.min(Math.max(1, tamanho), 100);
        return repository.findAll(PageRequest.of(
                paginaSegura,
                tamanhoSeguro,
                Sort.by(Sort.Direction.DESC, "dataHora")
        ));
    }
}
