package br.com.mercator.shared;

/** Representação JSON de dinheiro (ADR-007): amount em string para não perder precisão. */
public record MoneyResponse(String amount, String currency) {

	public static MoneyResponse from(Money money) {
		return new MoneyResponse(money.amount().toPlainString(), Money.CURRENCY);
	}

}
