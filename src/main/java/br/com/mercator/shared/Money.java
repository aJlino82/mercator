package br.com.mercator.shared;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Value Object de dinheiro: imutável, escala 2, nunca negativo, moeda única (BRL).
 * Igualdade por valor (record), por isso a escala é normalizada no construtor.
 */
public record Money(BigDecimal amount) {

	public static final String CURRENCY = "BRL";
	public static final Money ZERO = new Money(BigDecimal.ZERO);

	public Money {
		if (amount == null) {
			throw new IllegalArgumentException("Valor monetário é obrigatório");
		}
		amount = amount.setScale(2, RoundingMode.HALF_UP);
		if (amount.signum() < 0) {
			throw new IllegalArgumentException("Valor monetário não pode ser negativo");
		}
	}

	public static Money of(BigDecimal amount) {
		return new Money(amount);
	}

	public static Money of(String amount) {
		return new Money(new BigDecimal(amount));
	}

	public Money add(Money other) {
		return new Money(amount.add(other.amount));
	}

	public Money subtract(Money other) {
		return new Money(amount.subtract(other.amount));
	}

	/** Multiplica por uma quantidade (ex.: 0.350 kg) e arredonda para centavos. */
	public Money multiply(BigDecimal quantity) {
		return new Money(amount.multiply(quantity));
	}

	public boolean isZero() {
		return amount.signum() == 0;
	}

}
