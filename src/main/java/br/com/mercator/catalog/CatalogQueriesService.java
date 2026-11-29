package br.com.mercator.catalog;

import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;


/** Implementa o contrato público do módulo (usado por sales no futuro). */
@Service
class CatalogQueriesService implements CatalogQueries {

	private final ProductRepository products;

	CatalogQueriesService(ProductRepository products) {
		this.products = products;
	}

	@Override
	@Transactional(readOnly = true)
	public Optional<ProductSnapshot> findSellable(UUID productId, UUID variantId) {
		if (productId == null || variantId == null) {
			return Optional.empty();
		}
		return products.findById(productId)
				.filter(Product::isActive)
				.flatMap(p -> p.findVariant(variantId).filter(ProductVariant::isActive).map(v -> snapshot(p, v)));
	}

	@Override
	@Transactional(readOnly = true)
	public boolean variantExists(UUID variantId) {
		return variantId != null && products.variantExists(variantId);
	}

	@Override
	@Transactional(readOnly = true)
	public Optional<ProductSnapshot> findSellableByBarcode(String barcode) {
		if (barcode == null || barcode.isBlank()) {
			return Optional.empty();
		}
		String code = barcode.strip();
		return products.findByVariantBarcode(code)
				.filter(Product::isActive)
				.flatMap(p -> p.variants().stream()
						.filter(v -> code.equals(v.barcode()) && v.isActive())
						.findFirst()
						.map(v -> snapshot(p, v)));
	}

	private static ProductSnapshot snapshot(Product p, ProductVariant v) {
		return new ProductSnapshot(p.id(), p.name(), v.price(), p.saleUnit(), p.requiresPreparation(),
				v.id(), v.name(), v.sku());
	}

}
