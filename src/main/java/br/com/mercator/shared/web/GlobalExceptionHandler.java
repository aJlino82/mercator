package br.com.mercator.shared.web;

import java.net.URI;
import java.util.List;
import java.util.Map;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import br.com.mercator.shared.BusinessRuleException;
import br.com.mercator.shared.NotFoundException;

/** Único lugar que converte exceções em HTTP (ProblemDetail, RFC 9457). Ver ADR-007. */
@RestControllerAdvice
class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

	@ExceptionHandler(NotFoundException.class)
	ResponseEntity<ProblemDetail> notFound(NotFoundException ex) {
		return problem(HttpStatus.NOT_FOUND, "not-found", "Recurso não encontrado", "NOT_FOUND", ex.getMessage());
	}

	@ExceptionHandler(BusinessRuleException.class)
	ResponseEntity<ProblemDetail> businessRule(BusinessRuleException ex) {
		return problem(HttpStatus.CONFLICT, "business-rule", "Regra de negócio violada", ex.code(), ex.getMessage());
	}

	/** Invariantes do domínio (Money, Product...) lançam IllegalArgumentException. */
	@ExceptionHandler(IllegalArgumentException.class)
	ResponseEntity<ProblemDetail> invalidArgument(IllegalArgumentException ex) {
		return problem(HttpStatus.BAD_REQUEST, "validation", "Dados inválidos", "VALIDATION", ex.getMessage());
	}

	/** Duas alterações concorrentes no mesmo registro versionado (@Version): quem chegou depois recarrega e tenta de novo. */
	@ExceptionHandler(OptimisticLockingFailureException.class)
	ResponseEntity<ProblemDetail> optimisticLock(OptimisticLockingFailureException ex) {
		return problem(HttpStatus.CONFLICT, "conflict", "Conflito de concorrência", "CONCURRENT_UPDATE",
				"O registro foi alterado por outra operação; recarregue e tente novamente");
	}

	/** Rede de segurança para corridas em constraints únicas do banco. */
	@ExceptionHandler(DataIntegrityViolationException.class)
	ResponseEntity<ProblemDetail> dataIntegrity(DataIntegrityViolationException ex) {
		return problem(HttpStatus.CONFLICT, "conflict", "Conflito de dados", "DATA_CONFLICT",
				"A operação viola uma restrição de integridade dos dados");
	}

	@Override
	protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex,
			HttpHeaders headers, HttpStatusCode status, WebRequest request) {
		List<Map<String, String>> errors = ex.getBindingResult().getFieldErrors().stream()
				.map(e -> Map.of("field", e.getField(), "message", String.valueOf(e.getDefaultMessage())))
				.toList();
		ProblemDetail body = build(HttpStatus.BAD_REQUEST, "validation", "Dados inválidos", "VALIDATION",
				"Um ou mais campos são inválidos");
		body.setProperty("errors", errors);
		return handleExceptionInternal(ex, body, headers, status, request);
	}

	private static ResponseEntity<ProblemDetail> problem(HttpStatus status, String slug, String title, String code,
			String detail) {
		return ResponseEntity.status(status).body(build(status, slug, title, code, detail));
	}

	private static ProblemDetail build(HttpStatus status, String slug, String title, String code, String detail) {
		ProblemDetail pd = ProblemDetail.forStatusAndDetail(status, detail);
		pd.setType(URI.create("/problems/" + slug));
		pd.setTitle(title);
		pd.setProperty("code", code);
		return pd;
	}

}
