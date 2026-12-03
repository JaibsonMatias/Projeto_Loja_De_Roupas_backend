
package sistema_loja_roupas.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.format.annotation.DateTimeFormat;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.CrossOrigin;
import sistema_loja_roupas.dto.*;
import org.springframework.web.bind.annotation.RequestParam;
import sistema_loja_roupas.entity.Venda;
import sistema_loja_roupas.service.VendaService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.http.ResponseEntity;


@RestController
@RequestMapping("/vendas")
public class VendaController {

    private final VendaService vendaService;

    public VendaController(VendaService vendaService) {
        this.vendaService = vendaService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Venda criarVenda(@Valid @RequestBody VendaRequest request) {
        return vendaService.criarVenda(request);
    }

    @GetMapping
    public java.util.List<Venda> listarVendas() {
        return vendaService.listarVendas();
    }

    @GetMapping("/pagina")
    public Page<Venda> listarVendasPaginado(
            @RequestParam(defaultValue = "0") int pagina,
            @RequestParam(defaultValue = "20") int tamanho) {
        return vendaService.listarVendasPaginado(pagina, tamanho);
    }

    @GetMapping("/{id}")
    public Venda buscarVendaPorId(@PathVariable Long id) {
        return vendaService.buscarVendaPorId(id);
    }


    @GetMapping("/{id}/itens")
    public java.util.List<ItemVendaResponse> buscarItensPorVenda(
            @PathVariable Long id) {

        return vendaService.buscarItensPorVenda(id);
    }

    @PatchMapping("/{id}/cancelar")
    @ResponseStatus(HttpStatus.OK)
    public Venda cancelarVenda(@PathVariable Long id) {
        return vendaService.cancelarVenda(id);
    }

    @GetMapping("/historico")
    public List<Venda> buscarHistorico(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime dataInicio,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime dataFim,

            @RequestParam(required = false)
            Long clienteId,

            @RequestParam(required = false)
            String status) {

        return vendaService.buscarHistorico(
                dataInicio,
                dataFim,
                clienteId,
                status
        );
    }
    @GetMapping("/relatorio/resumo")
    public RelatorioVendasResumoDTO gerarResumoVendas(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime dataInicio,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime dataFim) {

        return vendaService.gerarResumoVendas(dataInicio, dataFim);
    }

    @GetMapping("/relatorio/produtos-mais-vendidos")
    public List<ProdutoMaisVendidoDTO> gerarRelatorioProdutosMaisVendidos(

            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime dataInicio,

            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime dataFim,

            @RequestParam(defaultValue = "QUANTIDADE")
            String tipoOrdenacao) {

        return vendaService.gerarRelatorioProdutosMaisVendidos(
                dataInicio,
                dataFim,
                tipoOrdenacao
        );
    }
    @GetMapping("/relatorio/vendas-por-categoria")
    public ResponseEntity<List<CategoriaMaisVendidaDTO>> relatorioVendasPorCategoria(
            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime dataInicio,

            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime dataFim) {

        return ResponseEntity.ok(
                vendaService.gerarRelatorioVendasPorCategoria(
                        dataInicio,
                        dataFim
                )
        );
    }
    @CrossOrigin(origins = "http://localhost:3000")
    @GetMapping("/relatorio/gerencial")
    public ResponseEntity<RelatorioGerencialDTO> relatorioGerencial(
            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime dataInicio,

            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime dataFim) {

        return ResponseEntity.ok(
                vendaService.gerarRelatorioGerencial(
                        dataInicio,
                        dataFim
                )
        );
    }
    @CrossOrigin(origins = "http://localhost:3000")
    @GetMapping("/relatorio/faturamento-diario")
    public ResponseEntity<List<FaturamentoDiarioDTO>> relatorioFaturamentoDiario(

            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime dataInicio,

            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime dataFim) {

        return ResponseEntity.ok(
                vendaService.gerarFaturamentoPorDia(
                        dataInicio,
                        dataFim
                )
        );
    }

}






