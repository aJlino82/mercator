package br.com.mercator.inventory;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** Linha do razão. quantity é o delta com sinal; resultingQuantity, o saldo depois. */
record MovementResponse(
		UUID id,
		UUID stockItemId,
		MovementType type,
		BigDecimal quantity,
		BigDecimal resultingQuantity,
		String reason,
		Instant createdAt) {

	static MovementResponse from(StockMovement m) {
		return new MovementResponse(m.id(), m.stockItemId(), m.type(), m.quantity(), m.resultingQuantity(),
				m.reason(), m.createdAt());
	}

}
