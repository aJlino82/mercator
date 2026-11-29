package app.commerce.catalog.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;

import org.junit.jupiter.api.Test;

import app.commerce.catalog.SaleUnit;
import app.commerce.shared.Money;

class ProductTests {

	private final UUID category = UUID.randomUUID();

	private Product valid() {
		return Product.create("  X-Burger ", "Pão e carne", " SKU-1 ", category, Money.of("25.9"), SaleUnit.UNIT, true);
	}

	@Test
	void createsActiveProductWithNormalizedFields() {
		Product p = valid();
		assertNotNull(p.id());
		assertTrue(p.isActive());
		assertEquals("X-Burger", p.name());
		assertEquals("SKU-1", p.sku());
		assertEquals(Money.of("25.90"), p.price());
		assertTrue(p.requiresPreparation());
	}

	@Test
	void blankSkuBecomesNull() {
		assertNull(Product.create("Suco", null, "  ", category, Money.of("8"), SaleUnit.UNIT, false).sku());
	}

	@Test
	void rejectsInvalidData() {
		assertThrows(IllegalArgumentException.class,
				() -> Product.create(" ", null, null, category, Money.of("1"), SaleUnit.UNIT, false));
		assertThrows(IllegalArgumentException.class,
				() -> Product.create("A", null, null, null, Money.of("1"), SaleUnit.UNIT, false));
		assertThrows(IllegalArgumentException.class,
				() -> Product.create("A", null, null, category, null, SaleUnit.UNIT, false));
		assertThrows(IllegalArgumentException.class,
				() -> Product.create("A", null, null, category, Money.of("1"), null, false));
		assertThrows(IllegalArgumentException.class,
				() -> Product.create("A".repeat(151), null, null, category, Money.of("1"), SaleUnit.UNIT, false));
	}

	@Test
	void deactivatesAndReactivates() {
		Product p = valid();
		p.deactivate();
		assertFalse(p.isActive());
		p.activate();
		assertTrue(p.isActive());
	}

	@Test
	void updateChangesDataAndKeepsActiveFlag() {
		Product p = valid();
		p.deactivate();
		p.update("Suco", null, null, category, Money.of("9"), SaleUnit.LITER, false);
		assertEquals("Suco", p.name());
		assertEquals(SaleUnit.LITER, p.saleUnit());
		assertFalse(p.isActive());
	}

}
