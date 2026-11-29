package app.commerce.catalog.web;

import java.time.Instant;
import java.util.UUID;

import app.commerce.catalog.SaleUnit;
import app.commerce.catalog.domain.Product;
import app.commerce.shared.MoneyResponse;

/** Representação REST do produto (a entidade nunca é serializada). */
record ProductResponse(
		UUID id,
		String name,
		String description,
		String sku,
		UUID categoryId,
		MoneyResponse price,
		SaleUnit saleUnit,
		boolean active,
		boolean requiresPreparation,
		Instant createdAt,
		Instant updatedAt) {

	static ProductResponse from(Product p) {
		return new ProductResponse(p.id(), p.name(), p.description(), p.sku(), p.categoryId(),
				MoneyResponse.from(p.price()), p.saleUnit(), p.isActive(), p.requiresPreparation(),
				p.createdAt(), p.updatedAt());
	}

}
