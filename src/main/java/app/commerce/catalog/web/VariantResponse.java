package app.commerce.catalog.web;

import java.time.Instant;
import java.util.UUID;

import app.commerce.catalog.domain.ProductVariant;
import app.commerce.shared.MoneyResponse;

record VariantResponse(
		UUID id,
		String name,
		String sku,
		MoneyResponse price,
		boolean active,
		Instant createdAt,
		Instant updatedAt) {

	static VariantResponse from(ProductVariant v) {
		return new VariantResponse(v.id(), v.name(), v.sku(), MoneyResponse.from(v.price()), v.isActive(),
				v.createdAt(), v.updatedAt());
	}

}
