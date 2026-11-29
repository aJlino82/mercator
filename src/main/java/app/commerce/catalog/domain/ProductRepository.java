package app.commerce.catalog.domain;

import java.util.Optional;
import java.util.UUID;

import app.commerce.shared.PageResult;

/** Porta de persistência (DIP): o domínio define, a infrastructure implementa. */
public interface ProductRepository {

	Product save(Product product);

	Optional<Product> findById(UUID id);

	Optional<Product> findBySku(String sku);

	/** Há outra variação (id diferente de exceptVariantId) com este SKU? */
	boolean variantSkuTaken(String sku, UUID exceptVariantId);

	/** Lista ordenada por nome; active == null traz todos. */
	PageResult<Product> findPage(Boolean active, int page, int size);

}
