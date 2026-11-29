package br.com.mercator.catalog;

import java.time.Instant;
import java.util.UUID;

import br.com.mercator.shared.MoneyResponse;

record VariantResponse(
		UUID id,
		String name,
		String sku,
		String barcode,
		MoneyResponse price,
		boolean active,
		Instant createdAt,
		Instant updatedAt) {

	static VariantResponse from(ProductVariant v) {
		return new VariantResponse(v.id(), v.name(), v.sku(), v.barcode(), MoneyResponse.from(v.price()),
				v.isActive(), v.createdAt(), v.updatedAt());
	}

}
