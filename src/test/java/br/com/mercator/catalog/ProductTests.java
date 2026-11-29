package br.com.mercator.catalog;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import br.com.mercator.shared.BusinessRuleException;
import br.com.mercator.shared.Money;
import br.com.mercator.shared.NotFoundException;

class ProductTests {

	private final UUID category = UUID.randomUUID();

	private Product valid() {
		return Product.create("  X-Burger ", "Pão e carne", category, SaleUnit.UNIT, true, Money.of("25.9"),
				" SKU-1 ", " 789 ");
	}

	private Product simple(Money price, String sku) {
		return Product.create("A", null, category, SaleUnit.UNIT, false, price, sku, null);
	}

	@Test
	void createsActiveProductWithStandardVariant() {
		Product p = valid();
		assertNotNull(p.id());
		assertTrue(p.isActive());
		assertEquals("X-Burger", p.name());
		assertTrue(p.requiresPreparation());
		assertEquals(1, p.variants().size());
		ProductVariant standard = p.variants().get(0);
		assertEquals("Padrão", standard.name());
		assertEquals("SKU-1", standard.sku());
		assertEquals("789", standard.barcode());
		assertEquals(Money.of("25.90"), standard.price());
		assertTrue(standard.isActive());
	}

	@Test
	void blankSkuIsGeneratedAndBlankBarcodeStaysNull() {
		ProductVariant v = Product.create("Suco", null, category, SaleUnit.UNIT, false, Money.of("8"), "  ", " ")
				.variants().get(0);
		assertTrue(v.sku().matches("SKU-[0-9A-F]{8}"), v.sku());
		assertNull(v.barcode());
		assertFalse(simple(Money.of("1"), null).variants().get(0).sku().equals(v.sku()));
	}

	@Test
	void priceIsRequired() {
		assertThrows(IllegalArgumentException.class, () -> simple(null, null));
	}

	@Test
	void rejectsInvalidData() {
		assertThrows(IllegalArgumentException.class,
				() -> Product.create(" ", null, category, SaleUnit.UNIT, false, Money.of("1"), null, null));
		assertThrows(IllegalArgumentException.class,
				() -> Product.create("A", null, null, SaleUnit.UNIT, false, Money.of("1"), null, null));
		assertThrows(IllegalArgumentException.class,
				() -> Product.create("A", null, category, null, false, Money.of("1"), null, null));
		assertThrows(IllegalArgumentException.class,
				() -> Product.create("A".repeat(151), null, category, SaleUnit.UNIT, false, Money.of("1"), null, null));
		assertThrows(IllegalArgumentException.class,
				() -> Product.create("A", null, category, SaleUnit.UNIT, false, Money.of("1"), null, "1".repeat(21)));
	}

	@Test
	void allowsZeroPrice() {
		Product p = simple(Money.ZERO, null);
		assertTrue(p.variants().get(0).price().isZero());
		assertTrue(p.variants().get(0).isActive());
		p.addVariant("Pequeno", null, null, Money.of("0"));
		assertTrue(p.variants().get(1).price().isZero());
	}

	@Test
	void addsVariantsWithOwnPriceAndRejectsDuplicateName() {
		Product p = valid();
		ProductVariant m = p.addVariant(" M ", " V-M ", "123", Money.of("30"));
		assertEquals("M", m.name());
		assertEquals("V-M", m.sku());
		assertEquals("123", m.barcode());
		assertEquals(Money.of("30.00"), m.price());
		assertTrue(m.isActive());
		assertTrue(p.addVariant("P", null, null, Money.of("1")).sku().startsWith("SKU-"));
		BusinessRuleException ex = assertThrows(BusinessRuleException.class,
				() -> p.addVariant("m", null, null, Money.of("1")));
		assertEquals("VARIANT_NAME_TAKEN", ex.code());
		assertThrows(BusinessRuleException.class, () -> p.addVariant("padrão", null, null, Money.of("1")));
		assertThrows(IllegalArgumentException.class, () -> p.addVariant("G", null, null, null));
		assertThrows(IllegalArgumentException.class, () -> p.addVariant(" ", null, null, Money.of("1")));
	}

	@Test
	void updatesVariantKeepingSkuWhenBlankAndClearingBarcode() {
		Product p = valid();
		ProductVariant m = p.addVariant("M", "V-M", "123", Money.of("30"));
		p.addVariant("G", null, null, Money.of("35"));
		p.updateVariant(m.id(), "Médio", " ", " ", Money.of("31"));
		assertEquals("Médio", p.variant(m.id()).name());
		assertEquals("V-M", p.variant(m.id()).sku());
		assertNull(p.variant(m.id()).barcode());
		assertThrows(BusinessRuleException.class, () -> p.updateVariant(m.id(), "G", null, null, Money.of("31")));
		assertThrows(NotFoundException.class, () -> p.variant(UUID.randomUUID()));
	}

	@Test
	void cannotDeactivateLastActiveVariant() {
		Product p = simple(Money.of("5"), null);
		UUID standard = p.variants().get(0).id();
		BusinessRuleException ex = assertThrows(BusinessRuleException.class, () -> p.deactivateVariant(standard));
		assertEquals("LAST_ACTIVE_VARIANT", ex.code());
		assertTrue(p.variant(standard).isActive());

		ProductVariant g = p.addVariant("G", null, null, Money.of("9"));
		p.deactivateVariant(standard);
		assertFalse(p.variant(standard).isActive());
		assertThrows(BusinessRuleException.class, () -> p.deactivateVariant(g.id()));
		p.activateVariant(standard);
		p.deactivateVariant(g.id());
		assertTrue(p.variant(standard).isActive());
	}

	@Test
	void replacesAttributesAndValidates() {
		Product p = valid();
		p.replaceAttributes(Map.of(" cor ", " azul ", "tamanho", "grande"));
		assertEquals(Map.of("cor", "azul", "tamanho", "grande"), p.attributes());
		p.replaceAttributes(Map.of("cor", "verde"));
		assertEquals(Map.of("cor", "verde"), p.attributes());
		assertThrows(IllegalArgumentException.class, () -> p.replaceAttributes(Map.of(" ", "x")));
		assertThrows(IllegalArgumentException.class, () -> p.replaceAttributes(Map.of("cor", " ")));
		assertThrows(IllegalArgumentException.class, () -> p.replaceAttributes(Map.of("Cor", "a", "cor", "b")));
		p.replaceAttributes(null);
		assertTrue(p.attributes().isEmpty());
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
	void updateChangesDataAndKeepsActiveFlagAndVariants() {
		Product p = valid();
		p.deactivate();
		p.update("Suco", null, category, SaleUnit.LITER, false);
		assertEquals("Suco", p.name());
		assertEquals(SaleUnit.LITER, p.saleUnit());
		assertFalse(p.isActive());
		assertEquals(1, p.variants().size());
	}


	@Test
	void removeVariantKeepsAtLeastOne() {
		Product p = valid();
		ProductVariant m = p.addVariant("M", null, null, Money.of("30"));
		p.removeVariant(m.id());
		assertEquals(1, p.variants().size());
		UUID last = p.variants().get(0).id();
		assertEquals("LAST_VARIANT", assertThrows(BusinessRuleException.class, () -> p.removeVariant(last)).code());
		assertThrows(br.com.mercator.shared.NotFoundException.class, () -> p.removeVariant(UUID.randomUUID()));
	}

}
