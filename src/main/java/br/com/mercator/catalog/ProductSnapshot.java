package br.com.mercator.catalog;

import java.util.UUID;

import br.com.mercator.shared.Money;

/**
 * Foto imutável de uma variação vendável; é o que o módulo sales guarda no item do pedido (ADR-010).
 * id é o do produto; price, sku e variantName são os da variação.
 */
public record ProductSnapshot(
		UUID id,
		String name,
		Money price,
		SaleUnit unit,
		boolean requiresPreparation,
		UUID variantId,
		String variantName,
		String sku) {
}
