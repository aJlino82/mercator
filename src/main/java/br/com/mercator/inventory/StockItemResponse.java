package br.com.mercator.inventory;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** Representação REST do estoque, com os avisos negative e belowMinimum (ADR-013). */
record StockItemResponse(
		UUID id,
		UUID variantId,
		BigDecimal quantity,
		BigDecimal minimum,
		boolean negative,
		boolean belowMinimum,
		Instant createdAt,
		Instant updatedAt) {

	static StockItemResponse from(StockItem i) {
		return new StockItemResponse(i.id(), i.variantId(), i.quantity(), i.minimum(), i.negative(),
				i.belowMinimum(), i.createdAt(), i.updatedAt());
	}

}
