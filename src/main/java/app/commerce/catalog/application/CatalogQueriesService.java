package app.commerce.catalog.application;

import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import app.commerce.catalog.CatalogQueries;
import app.commerce.catalog.ProductSnapshot;
import app.commerce.catalog.domain.Product;
import app.commerce.catalog.domain.ProductRepository;

/** Implementa o contrato público do módulo (usado por sales no futuro). */
@Service
class CatalogQueriesService implements CatalogQueries {

	private final ProductRepository products;

	CatalogQueriesService(ProductRepository products) {
		this.products = products;
	}

	@Override
	@Transactional(readOnly = true)
	public Optional<ProductSnapshot> findSellable(UUID productId) {
		return products.findById(productId)
				.filter(Product::isActive)
				.map(p -> new ProductSnapshot(p.id(), p.name(), p.price(), p.saleUnit(), p.requiresPreparation()));
	}

}
