package br.com.mercator.catalog;

import java.util.UUID;

import br.com.mercator.shared.MoneyResponse;

/** Variação vendável resolvida (ex.: pelo leitor de código de barras). */
record SellableResponse(
		UUID productId,
		String productName,
		UUID variantId,
		String variantName,
		String sku,
		MoneyResponse price,
		SaleUnit saleUnit,
		boolean requiresPreparation) {

	static SellableResponse from(ProductSnapshot s) {
		return new SellableResponse(s.id(), s.name(), s.variantId(), s.variantName(), s.sku(),
				MoneyResponse.from(s.price()), s.unit(), s.requiresPreparation());
	}

}
