package app.commerce.catalog.infrastructure;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;

import app.commerce.catalog.domain.Product;
import app.commerce.catalog.domain.ProductRepository;
import app.commerce.shared.PageResult;
import app.commerce.shared.PageResult.PageMetadata;

/** Adapter: implementa a porta do domínio usando Spring Data JPA. */
@Repository
class JpaProductRepository implements ProductRepository {

	private final ProductJpaRepository jpa;

	JpaProductRepository(ProductJpaRepository jpa) {
		this.jpa = jpa;
	}

	@Override
	public Product save(Product product) {
		return jpa.save(product);
	}

	@Override
	public Optional<Product> findById(UUID id) {
		return jpa.findById(id);
	}

	@Override
	public Optional<Product> findBySku(String sku) {
		return jpa.findBySku(sku);
	}

	@Override
	public boolean variantSkuTaken(String sku, UUID exceptVariantId) {
		return jpa.existsVariantSku(sku, exceptVariantId);
	}

	@Override
	public PageResult<Product> findPage(Boolean active, int page, int size) {
		Pageable pageable = PageRequest.of(page, size, Sort.by("name"));
		Page<Product> result = active == null ? jpa.findAll(pageable) : jpa.findByActive(active, pageable);
		return new PageResult<>(result.getContent(),
				new PageMetadata(result.getSize(), result.getNumber(), result.getTotalElements(), result.getTotalPages()));
	}

}
