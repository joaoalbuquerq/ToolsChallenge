package com.joao.toolschallenger.api.pagamento.api;

import com.joao.toolschallenger.api.pagamento.api.dto.request.PagamentoRequest;
import com.joao.toolschallenger.api.pagamento.api.dto.response.PagamentoResponse;
import com.joao.toolschallenger.api.pagamento.api.mapper.PagamentoMapper;
import com.joao.toolschallenger.api.pagamento.service.PagamentoService;
import com.joao.toolschallenger.api.pagamento.service.dto.ResultadoPagamento;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.web.PagedModel;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

@RestController
@RequestMapping("/pagamentos")
public class PagamentoController {

    private final PagamentoService service;
    private final PagamentoMapper mapper;

    public PagamentoController(PagamentoService service, PagamentoMapper mapper) {
        this.service = service;
        this.mapper = mapper;
    }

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

    @GetMapping("/{id}")
    public PagamentoResponse buscarPorId(@PathVariable String id) {
        return mapper.toResponse(service.buscarPorId(id));
    }

    @GetMapping
    public PagedModel<PagamentoResponse> listar(
            @PageableDefault(size = 20, sort = "dataHora", direction = Sort.Direction.DESC) Pageable pageable) {
        return new PagedModel<>(service.listar(pageable).map(mapper::toResponse));
    }

    @PostMapping("/{id}/estorno")
    public PagamentoResponse estornar(@PathVariable String id) {
        return mapper.toResponse(service.estornar(id));
    }
}
