package app.commerce.catalog;

import java.util.UUID;

import app.commerce.shared.Money;

/**
 * Foto imutável de um produto vendável; é o que o módulo sales guarda no item do pedido.
 * Se vendido por variação, variantId/variantName vêm preenchidos e price é o preço da variação.
 */
public record ProductSnapshot(
		UUID id,
		String name,
		Money price,
		SaleUnit unit,
		boolean requiresPreparation,
		UUID variantId,
		String variantName) {
}
