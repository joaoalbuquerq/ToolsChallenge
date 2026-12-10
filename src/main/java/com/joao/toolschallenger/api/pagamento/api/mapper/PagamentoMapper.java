package com.joao.toolschallenger.api.pagamento.api.mapper;

import com.joao.toolschallenger.api.pagamento.api.dto.request.DescricaoRequest;
import com.joao.toolschallenger.api.pagamento.api.dto.request.FormaPagamentoRequest;
import com.joao.toolschallenger.api.pagamento.api.dto.request.PagamentoRequest;
import com.joao.toolschallenger.api.pagamento.api.dto.request.TransacaoRequest;
import com.joao.toolschallenger.api.pagamento.api.dto.response.DescricaoResponse;
import com.joao.toolschallenger.api.pagamento.api.dto.response.FormaPagamentoResponse;
import com.joao.toolschallenger.api.pagamento.api.dto.response.PagamentoResponse;
import com.joao.toolschallenger.api.pagamento.api.dto.response.TransacaoResponse;
import com.joao.toolschallenger.api.pagamento.api.exception.DataHoraInvalidaException;
import com.joao.toolschallenger.api.pagamento.domain.TipoPagamento;
import com.joao.toolschallenger.api.pagamento.domain.Transacao;
import com.joao.toolschallenger.api.pagamento.service.dto.NovoPagamento;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;

@Component
public class PagamentoMapper {

    /** "uuuu" (ano sem era) é obrigatório com STRICT; "yyyy" exigiria a era e falharia sempre. */
    private static final DateTimeFormatter DATA_HORA =
            DateTimeFormatter.ofPattern("dd/MM/uuuu HH:mm:ss").withResolverStyle(ResolverStyle.STRICT);

    public NovoPagamento toNovoPagamento(PagamentoRequest request) {
        TransacaoRequest transacao = request.transacao();
        DescricaoRequest descricao = transacao.descricao();
        FormaPagamentoRequest formaPagamento = transacao.formaPagamento();

        return new NovoPagamento(
                transacao.id(),
                transacao.cartao(),
                new BigDecimal(descricao.valor()),
                parseDataHora(descricao.dataHora()),
                descricao.estabelecimento(),
                TipoPagamento.fromDescricao(formaPagamento.tipo()),
                Integer.parseInt(formaPagamento.parcelas()));
    }

    public PagamentoResponse toResponse(Transacao transacao) {
        DescricaoResponse descricao = new DescricaoResponse(
                transacao.getValor().setScale(2, RoundingMode.UNNECESSARY).toPlainString(),
                DATA_HORA.format(transacao.getDataHora()),
                transacao.getEstabelecimento(),
                transacao.getNsu(),
                transacao.getCodigoAutorizacao(),
                transacao.getStatus().name());
        FormaPagamentoResponse formaPagamento = new FormaPagamentoResponse(
                transacao.getTipoPagamento().getDescricao(),
                String.valueOf(transacao.getParcelas()));

        return new PagamentoResponse(new TransacaoResponse(
                transacao.getCartao(), transacao.getIdTransacao(), descricao, formaPagamento));
    }

    private static LocalDateTime parseDataHora(String dataHora) {
        try {
            return LocalDateTime.parse(dataHora, DATA_HORA);
        } catch (DateTimeParseException e) {
            throw new DataHoraInvalidaException(dataHora);
        }
    }
}
