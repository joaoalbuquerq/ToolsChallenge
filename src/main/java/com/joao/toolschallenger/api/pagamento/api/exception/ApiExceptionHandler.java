package com.joao.toolschallenger.api.pagamento.api.exception;

import com.joao.toolschallenger.api.pagamento.exception.EstornoNaoPermitidoException;
import com.joao.toolschallenger.api.pagamento.exception.ParcelasInvalidasException;
import com.joao.toolschallenger.api.pagamento.exception.TransacaoNaoEncontradaException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.core.PropertyReferenceException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Set<String> VALIDACOES_DE_OBRIGATORIO = Set.of("NotNull", "NotBlank");

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        // Uma mensagem por campo; se o campo violou mais de uma regra, a de obrigatório vence.
        Map<String, String> erros = new LinkedHashMap<>();
        ex.getBindingResult().getFieldErrors().stream()
                .sorted(Comparator.comparing(erro -> !VALIDACOES_DE_OBRIGATORIO.contains(erro.getCode())))
                .forEach(erro -> erros.putIfAbsent(erro.getField(), mensagem(erro)));

        ProblemDetail problema = problema(HttpStatus.BAD_REQUEST, "Requisição inválida",
                "Um ou mais campos estão inválidos");
        problema.setProperty("erros", erros);
        return ResponseEntity.badRequest().body(problema);
    }

    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(HttpMessageNotReadableException ex,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        return ResponseEntity.badRequest().body(problema(HttpStatus.BAD_REQUEST, "Requisição inválida",
                "Corpo da requisição ausente ou com JSON malformado"));
    }

    @ExceptionHandler(DataHoraInvalidaException.class)
    ProblemDetail dataHoraInvalida(DataHoraInvalidaException ex) {
        return problema(HttpStatus.BAD_REQUEST, "Requisição inválida", ex.getMessage());
    }

    @ExceptionHandler(PropertyReferenceException.class)
    ProblemDetail ordenacaoInvalida(PropertyReferenceException ex) {
        return problema(HttpStatus.BAD_REQUEST, "Requisição inválida",
                "Não é possível ordenar pelo campo '" + ex.getPropertyName() + "'");
    }

    @ExceptionHandler(TransacaoNaoEncontradaException.class)
    ProblemDetail naoEncontrada(TransacaoNaoEncontradaException ex) {
        return problema(HttpStatus.NOT_FOUND, "Transação não encontrada", ex.getMessage());
    }

    @ExceptionHandler({EstornoNaoPermitidoException.class, ParcelasInvalidasException.class})
    ProblemDetail regraDeNegocio(RuntimeException ex) {
        return problema(HttpStatus.UNPROCESSABLE_CONTENT, "Regra de negócio violada", ex.getMessage());
    }

    @ExceptionHandler(OptimisticLockingFailureException.class)
    ProblemDetail conflitoDeConcorrencia(OptimisticLockingFailureException ex) {
        return problema(HttpStatus.CONFLICT, "Conflito",
                "A transação foi alterada por outra requisição; consulte o estado atual e tente novamente");
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    ProblemDetail conflitoDeDados(DataIntegrityViolationException ex) {
        return problema(HttpStatus.CONFLICT, "Conflito",
                "Já existe uma transação com este id ou os dados conflitam com o estado atual");
    }

    private static ProblemDetail problema(HttpStatus status, String titulo, String detalhe) {
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(status, detalhe);
        problema.setTitle(titulo);
        return problema;
    }

    private static String mensagem(FieldError erro) {
        return erro.getDefaultMessage() != null ? erro.getDefaultMessage() : "valor inválido";
    }
}
