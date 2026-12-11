package com.joao.toolschallenger.api.pagamento.api;

import com.joao.toolschallenger.api.pagamento.api.dto.request.PagamentoRequest;
import com.joao.toolschallenger.api.pagamento.api.dto.response.PagamentoResponse;
import com.joao.toolschallenger.api.pagamento.api.mapper.PagamentoMapper;
import com.joao.toolschallenger.api.pagamento.service.PagamentoService;
import com.joao.toolschallenger.api.pagamento.service.dto.ResultadoPagamento;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.web.PagedModel;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

@Tag(name = "Pagamentos", description = "Pagamento, consulta e estorno de transações de cartão")
@RestController
@RequestMapping("/pagamentos")
public class PagamentoController {

    private static final String PROBLEM_JSON = "application/problem+json";

    private final PagamentoService service;
    private final PagamentoMapper mapper;

    public PagamentoController(PagamentoService service, PagamentoMapper mapper) {
        this.service = service;
        this.mapper = mapper;
    }

    @Operation(summary = "Realiza um pagamento",
            description = "Autoriza a transação e gera NSU e código de autorização. Idempotente pelo id da "
                    + "transação: reenviar o mesmo id devolve a transação original com 200, sem gravar de novo.")
    @ApiResponse(responseCode = "201", description = "Pagamento autorizado",
            headers = @Header(name = "Location", description = "URL da transação criada"))
    @ApiResponse(responseCode = "200", description = "Id já existente: devolve a transação original (idempotência)")
    @ApiResponse(responseCode = "400", description = "Campos inválidos, data inexistente ou JSON malformado",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "422", description = "Quantidade de parcelas inválida para o tipo de pagamento",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "Conflito: mesmo id enviado em requisições simultâneas",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    @PostMapping
    public ResponseEntity<PagamentoResponse> pagar(@Valid @RequestBody PagamentoRequest request) {
        ResultadoPagamento resultado = service.pagar(mapper.toNovoPagamento(request));
        PagamentoResponse response = mapper.toResponse(resultado.transacao());

        if (!resultado.criada()) {
            return ResponseEntity.ok(response);
        }
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(resultado.transacao().getIdTransacao())
                .toUri();
        return ResponseEntity.created(location).body(response);
    }

    @Operation(summary = "Consulta uma transação pelo id")
    @ApiResponse(responseCode = "200", description = "Transação encontrada")
    @ApiResponse(responseCode = "404", description = "Transação não encontrada",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    @GetMapping("/{id}")
    public PagamentoResponse buscarPorId(
            @Parameter(description = "Id da transação enviado pelo cliente", example = "100023568900001")
            @PathVariable String id) {
        return mapper.toResponse(service.buscarPorId(id));
    }

    @Operation(summary = "Lista as transações",
            description = "Paginado; por padrão 20 por página, das mais recentes (dataHora) para as mais antigas. "
                    + "Tamanho máximo de página: 100.")
    @ApiResponse(responseCode = "200", description = "Página de transações")
    @ApiResponse(responseCode = "400", description = "Ordenação por campo inexistente",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    @GetMapping
    public PagedModel<PagamentoResponse> listar(
            @ParameterObject
            @PageableDefault(size = 20, sort = "dataHora", direction = Sort.Direction.DESC) Pageable pageable) {
        return new PagedModel<>(service.listar(pageable).map(mapper::toResponse));
    }

    @Operation(summary = "Estorna uma transação",
            description = "Só transações AUTORIZADAS podem ser estornadas; o status passa a CANCELADO.")
    @ApiResponse(responseCode = "200", description = "Transação estornada (status CANCELADO)")
    @ApiResponse(responseCode = "404", description = "Transação não encontrada",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "422", description = "Transação já cancelada ou negada",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "Estorno concorrente: a transação foi alterada por outra requisição",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    @PostMapping("/{id}/estorno")
    public PagamentoResponse estornar(
            @Parameter(description = "Id da transação enviado pelo cliente", example = "100023568900001")
            @PathVariable String id) {
        return mapper.toResponse(service.estornar(id));
    }
}
