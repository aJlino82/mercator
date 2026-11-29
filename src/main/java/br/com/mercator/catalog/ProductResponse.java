package br.com.mercator.catalog;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;


/** Representação REST do produto (a entidade nunca é serializada). Preço/SKU vivem nas variações (ADR-010). */
record ProductResponse(
		UUID id,
		String name,
		String description,
		UUID categoryId,
		SaleUnit saleUnit,
		boolean active,
		boolean requiresPreparation,
		Map<String, String> attributes,
		List<VariantResponse> variants,
		Instant createdAt,
		Instant updatedAt) {

	static ProductResponse from(Product p) {
		return new ProductResponse(p.id(), p.name(), p.description(), p.categoryId(), p.saleUnit(), p.isActive(),
				p.requiresPreparation(), p.attributes(), p.variants().stream().map(VariantResponse::from).toList(),
				p.createdAt(), p.updatedAt());
	}

}
