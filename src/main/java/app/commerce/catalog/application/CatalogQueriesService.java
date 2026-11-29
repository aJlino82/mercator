package app.commerce.catalog.application;

import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import app.commerce.catalog.CatalogQueries;
import app.commerce.catalog.ProductSnapshot;
import app.commerce.catalog.domain.Product;
import app.commerce.catalog.domain.ProductRepository;
import app.commerce.catalog.domain.ProductVariant;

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
		return products.findById(productId)
				.filter(Product::isActive)
				.flatMap(p -> variantId == null
						? Optional.of(snapshot(p))
						: p.findVariant(variantId).filter(ProductVariant::isActive).map(v -> snapshot(p, v)));
	}

	private static ProductSnapshot snapshot(Product p) {
		return new ProductSnapshot(p.id(), p.name(), p.price(), p.saleUnit(), p.requiresPreparation(), null, null);
	}

	private static ProductSnapshot snapshot(Product p, ProductVariant v) {
		return new ProductSnapshot(p.id(), p.name(), v.price(), p.saleUnit(), p.requiresPreparation(),
				v.id(), v.name());
	}

}
