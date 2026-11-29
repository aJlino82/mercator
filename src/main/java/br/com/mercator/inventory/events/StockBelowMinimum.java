package br.com.mercator.inventory.events;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** O saldo de uma variação cruzou o mínimo para baixo (estava no mínimo ou acima e ficou abaixo). */
public record StockBelowMinimum(
		UUID stockItemId,
		UUID variantId,
		BigDecimal quantity,
		BigDecimal minimum,
		Instant occurredAt) {
}
