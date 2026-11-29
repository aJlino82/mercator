package br.com.mercator.shared;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;

class MoneyTests {

	@Test
	void normalizesScaleToTwoDecimals() {
		assertEquals("12.50", Money.of("12.5").amount().toPlainString());
		assertEquals("0.13", Money.of("0.125").amount().toPlainString());
	}

	@Test
	void equalityIgnoresInputScale() {
		assertEquals(Money.of("10"), Money.of("10.00"));
	}

	@Test
	void rejectsNegativeAndNull() {
		assertThrows(IllegalArgumentException.class, () -> Money.of("-0.01"));
		assertThrows(IllegalArgumentException.class, () -> Money.of((BigDecimal) null));
	}

	@Test
	void addsSubtractsAndMultiplies() {
		assertEquals(Money.of("15.00"), Money.of("10.00").add(Money.of("5.00")));
		assertEquals(Money.of("4.00"), Money.of("10.00").subtract(Money.of("6.00")));
		assertEquals(Money.of("7.00"), Money.of("20.00").multiply(new BigDecimal("0.350")));
		assertThrows(IllegalArgumentException.class, () -> Money.of("1.00").subtract(Money.of("2.00")));
	}

	@Test
	void zeroIsAllowedAsAValidAmount() {
		assertTrue(Money.of("0").isZero());
		assertEquals("0.00", Money.of("0.00").amount().toPlainString());
	}

	@Test
	void zeroIsZero() {
		assertTrue(Money.ZERO.isZero());
	}

}
