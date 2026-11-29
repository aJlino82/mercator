package app.commerce.catalog;

import java.util.UUID;

import app.commerce.shared.Money;

/** Foto imutável de um produto vendável; é o que o módulo sales guarda no item do pedido. */
public record ProductSnapshot(
		UUID id,
		String name,
		Money price,
		SaleUnit unit,
		boolean requiresPreparation) {
}
