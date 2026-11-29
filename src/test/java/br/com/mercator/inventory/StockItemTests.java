package br.com.mercator.inventory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import br.com.mercator.inventory.events.StockBelowMinimum;

class StockItemTests {

	private static BigDecimal n(String v) {
		return new BigDecimal(v);
	}

	private static StockItem item(String minimum, String initial) {
		StockItem item = StockItem.create(UUID.randomUUID(), n(minimum));
		if (initial != null) {
			item.register(MovementType.ENTRY, n(initial), null);
			item.clearEvents();
		}
		return item;
	}

	@Test
	void startsAtZeroWithScale3() {
		StockItem item = StockItem.create(UUID.randomUUID(), null);

		assertEquals("0.000", item.quantity().toPlainString());
		assertEquals("0.000", item.minimum().toPlainString());
		assertFalse(item.negative());
		assertFalse(item.belowMinimum());
	}

	@Test
	void entryAddsAndLossSubtractsRecordingSignedDelta() {
		StockItem item = item("0", null);

		StockMovement entry = item.register(MovementType.ENTRY, n("10"), "  compra ");
		StockMovement loss = item.register(MovementType.LOSS, n("2.5"), null);

		assertEquals("10.000", entry.quantity().toPlainString());
		assertEquals("10.000", entry.resultingQuantity().toPlainString());
		assertEquals("compra", entry.reason());
		assertEquals("-2.500", loss.quantity().toPlainString());
		assertEquals("7.500", loss.resultingQuantity().toPlainString());
		assertEquals("7.500", item.quantity().toPlainString());
		assertEquals(item.id(), loss.stockItemId());
	}

	@Test
	void adjustmentTakesPhysicalCountAndRecordsDifference() {
		StockItem item = item("0", "10");

		StockMovement down = item.register(MovementType.ADJUSTMENT, n("8"), "contagem");
		assertEquals("-2.000", down.quantity().toPlainString());
		assertEquals("8.000", item.quantity().toPlainString());

		StockMovement up = item.register(MovementType.ADJUSTMENT, n("9.5"), null);
		assertEquals("1.500", up.quantity().toPlainString());
		assertEquals("9.500", up.resultingQuantity().toPlainString());

		StockMovement same = item.register(MovementType.ADJUSTMENT, n("9.5"), null);
		assertEquals("0.000", same.quantity().toPlainString());
	}

	@Test
	void adjustmentFromNegativeBalanceUsesCount() {
		StockItem item = item("0", "1");
		item.register(MovementType.SALE, n("4"), null);
		assertEquals("-3.000", item.quantity().toPlainString());

		StockMovement m = item.register(MovementType.ADJUSTMENT, n("5"), null);

		assertEquals("8.000", m.quantity().toPlainString());
		assertEquals("5.000", item.quantity().toPlainString());
	}

	@Test
	void salesMayMakeBalanceNegativeWithoutBlocking() {
		StockItem item = item("0", "1");

		item.register(MovementType.SALE, n("3"), "pedido");

		assertEquals("-2.000", item.quantity().toPlainString());
		assertTrue(item.negative());
		assertTrue(item.belowMinimum());
	}

	@Test
	void belowMinimumIsStrict() {
		StockItem item = item("5", "5");
		assertFalse(item.belowMinimum());

		item.register(MovementType.LOSS, n("0.001"), null);
		assertTrue(item.belowMinimum());
		assertFalse(item.negative());
	}

	@Test
	void crossingMinimumDownPublishesEventOnce() {
		StockItem item = item("5", "10");

		item.register(MovementType.LOSS, n("5"), null);
		assertTrue(item.events().isEmpty(), "no mínimo ainda não cruzou");

		item.register(MovementType.LOSS, n("1"), null);
		assertEquals(1, item.events().size());
		StockBelowMinimum event = (StockBelowMinimum) item.events().iterator().next();
		assertEquals(item.id(), event.stockItemId());
		assertEquals(item.variantId(), event.variantId());
		assertEquals("4.000", event.quantity().toPlainString());
		assertEquals("5.000", event.minimum().toPlainString());

		item.register(MovementType.LOSS, n("1"), null);
		assertEquals(1, item.events().size(), "já estava abaixo: não repete");

		item.clearEvents();
		assertTrue(item.events().isEmpty());
	}

	@Test
	void crossingByAdjustmentAndNoEventWhenGoingUp() {
		StockItem item = item("5", "10");
		item.register(MovementType.ADJUSTMENT, n("2"), null);
		assertEquals(1, item.events().size());
		item.clearEvents();

		item.register(MovementType.ENTRY, n("20"), null);
		item.register(MovementType.ADJUSTMENT, n("30"), null);
		assertTrue(item.events().isEmpty());
	}

	@Test
	void invalidQuantitiesAreRejected() {
		StockItem item = item("0", "10");

		assertThrows(IllegalArgumentException.class, () -> item.register(MovementType.ENTRY, n("0"), null));
		assertThrows(IllegalArgumentException.class, () -> item.register(MovementType.ENTRY, n("-1"), null));
		assertThrows(IllegalArgumentException.class, () -> item.register(MovementType.LOSS, n("0"), null));
		assertThrows(IllegalArgumentException.class, () -> item.register(MovementType.ADJUSTMENT, n("-1"), null));
		assertThrows(IllegalArgumentException.class, () -> item.register(MovementType.ENTRY, n("1.0001"), null));
		assertThrows(IllegalArgumentException.class, () -> item.register(MovementType.ENTRY, null, null));
		assertThrows(IllegalArgumentException.class, () -> item.register(null, n("1"), null));
		assertThrows(IllegalArgumentException.class,
				() -> item.register(MovementType.ENTRY, n("1"), "x".repeat(201)));
		assertEquals("10.000", item.quantity().toPlainString());
	}

	@Test
	void minimumMustBeNonNegativeAndWithinScale() {
		assertThrows(IllegalArgumentException.class, () -> StockItem.create(UUID.randomUUID(), n("-1")));
		assertThrows(IllegalArgumentException.class, () -> StockItem.create(UUID.randomUUID(), n("1.0001")));
		assertThrows(IllegalArgumentException.class, () -> StockItem.create(null, n("1")));

		StockItem item = item("1", null);
		item.changeMinimum(n("2.5"));
		assertEquals("2.500", item.minimum().toPlainString());
		assertThrows(IllegalArgumentException.class, () -> item.changeMinimum(n("-0.001")));
	}

}
