package br.com.mercator.shared;

/** Conflito de regra de negócio (ex.: SKU duplicado). Convertida em 409; o code é estável para o cliente. */
public class BusinessRuleException extends RuntimeException {

	private final String code;

	public BusinessRuleException(String code, String message) {
		super(message);
		this.code = code;
	}

	public String code() {
		return code;
	}

}
