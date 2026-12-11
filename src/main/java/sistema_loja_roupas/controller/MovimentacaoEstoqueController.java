
package sistema_loja_roupas.controller;

import jakarta.validation.Valid;
import sistema_loja_roupas.dto.MovimentacaoEstoqueRequest;
import sistema_loja_roupas.entity.MovimentacaoEstoque;
import sistema_loja_roupas.service.MovimentacaoEstoqueService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import java.time.LocalDateTime;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.domain.Sort;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import sistema_loja_roupas.dto.RelatorioMovimentacaoEstoqueResponse;
import sistema_loja_roupas.dto.MovimentacaoEstoqueDiariaResponse;
import sistema_loja_roupas.dto.MovimentacaoEstoqueMensalResponse;


@RestController
@RequestMapping("/movimentacoes-estoque")
public class MovimentacaoEstoqueController {

    private final MovimentacaoEstoqueService movimentacaoService;

    public MovimentacaoEstoqueController(
            MovimentacaoEstoqueService movimentacaoService) {
        this.movimentacaoService = movimentacaoService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public MovimentacaoEstoque registrar(
            @Valid @RequestBody MovimentacaoEstoqueRequest request) {

        return movimentacaoService.registrarMovimentacao(request);
    }

    @GetMapping
    public List<MovimentacaoEstoque> listarTodas() {
        return movimentacaoService.listarTodas();
    }

    @GetMapping("/produto/{produtoId}")
    public List<MovimentacaoEstoque> listarPorProduto(
            @PathVariable Long produtoId) {

        return movimentacaoService.listarPorProduto(produtoId);
    }
    @GetMapping("/filtros")
    public List<MovimentacaoEstoque> buscarComFiltros(

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime dataInicio,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime dataFim,

            @RequestParam(required = false)
            String tipo,

            @RequestParam(required = false)
            Long produtoId) {

        return movimentacaoService.buscarComFiltros(
                dataInicio,
                dataFim,
                tipo,
                produtoId
        );
    }
    @GetMapping("/paginado")
    public Page<MovimentacaoEstoque> listarPaginado(
            @PageableDefault(
                    page = 0,
                    size = 10,
                    sort = "dataMovimentacao",
                    direction = Sort.Direction.DESC
            ) Pageable pageable) {

        return movimentacaoService.listarPaginado(pageableSeguro(pageable));
    }

    @GetMapping("/filtros/paginado")
    public Page<MovimentacaoEstoque> buscarComFiltrosPaginado(

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime dataInicio,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime dataFim,

            @RequestParam(required = false)
            String tipo,

            @RequestParam(required = false)
            Long produtoId,

            @PageableDefault(
                    page = 0,
                    size = 10,
                    sort = "dataMovimentacao",
                    direction = Sort.Direction.DESC
            ) Pageable pageable) {

        return movimentacaoService.buscarComFiltrosPaginado(
                dataInicio,
                dataFim,
                tipo,
                produtoId,
                pageableSeguro(pageable)
        );
    }

    @GetMapping("/exportar/excel")
    public ResponseEntity<byte[]> exportarExcel(

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime dataInicio,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime dataFim,

            @RequestParam(required = false)
            String tipo,

            @RequestParam(required = false)
            Long produtoId) {

        byte[] arquivo = movimentacaoService.exportarExcel(
                dataInicio,
                dataFim,
                tipo,
                produtoId
        );

        return ResponseEntity.ok()
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=movimentacoes_estoque.xlsx"
                )
                .contentType(
                        MediaType.parseMediaType(
                                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
                        )
                )
                .body(arquivo);
    }
    @GetMapping("/relatorio")
    public RelatorioMovimentacaoEstoqueResponse gerarRelatorioMovimentacoes(

            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime dataInicio,

            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime dataFim) {

        return movimentacaoService.gerarRelatorioMovimentacoes(
                dataInicio,
                dataFim
        );
    }
    @GetMapping("/relatorio/exportar/excel")
    public ResponseEntity<byte[]> exportarRelatorioExcel(

            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime dataInicio,

            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime dataFim) {

        byte[] arquivo = movimentacaoService.exportarRelatorioExcel(
                dataInicio,
                dataFim
        );

        return ResponseEntity.ok()
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=relatorio_movimentacoes_estoque.xlsx"
                )
                .contentType(
                        MediaType.parseMediaType(
                                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
                        )
                )
                .body(arquivo);
    }
    @GetMapping("/relatorio/diario")
    public List<MovimentacaoEstoqueDiariaResponse> gerarRelatorioDiario(
            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime dataInicio,

            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime dataFim) {

        return movimentacaoService.gerarRelatorioDiario(
                dataInicio,
                dataFim
        );
    }
    @GetMapping("/relatorio/diario/exportar/excel")
    public ResponseEntity<byte[]> exportarRelatorioDiarioExcel(
            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime dataInicio,

            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime dataFim) {

        byte[] arquivo = movimentacaoService.exportarRelatorioDiarioExcel(
                dataInicio,
                dataFim
        );

        return ResponseEntity.ok()
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=relatorio_diario_estoque.xlsx"
                )
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .body(arquivo);
    }
    @GetMapping("/relatorio/mensal")
    public List<MovimentacaoEstoqueMensalResponse> gerarRelatorioMensal(
            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime dataInicio,

            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime dataFim) {

        return movimentacaoService.gerarRelatorioMensal(
                dataInicio,
                dataFim
        );
    }
    @GetMapping("/relatorio/mensal/exportar/excel")
    public ResponseEntity<byte[]> exportarRelatorioMensalExcel(
            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime dataInicio,

            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime dataFim) {

        byte[] arquivo = movimentacaoService.exportarRelatorioMensalExcel(
                dataInicio,
                dataFim
        );

        return ResponseEntity.ok()
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=relatorio_mensal_estoque.xlsx"
                )
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .body(arquivo);
    }



    private Pageable pageableSeguro(Pageable pageable) {
        int pagina = Math.max(0, pageable.getPageNumber());
        int tamanho = Math.min(Math.max(1, pageable.getPageSize()), 100);
        Sort ordenacao = pageable.getSort().isSorted()
                ? pageable.getSort()
                : Sort.by(Sort.Direction.DESC, "dataMovimentacao");

        if (ordenacao.getOrderFor("id") == null) {
            ordenacao = ordenacao.and(Sort.by(Sort.Direction.DESC, "id"));
        }

        return PageRequest.of(pagina, tamanho, ordenacao);
    }
}
