package br.com.mercator.catalog;

import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.mercator.shared.NotFoundException;

/** Casos de uso de variação. Tudo passa pelo aggregate Product; aqui só SKU e código de barras únicos (precisam do banco). */
@Service
class ProductVariantService {

	private final ProductRepository products;
	private final VariantUniqueness uniqueness;

	ProductVariantService(ProductRepository products, VariantUniqueness uniqueness) {
		this.products = products;
		this.uniqueness = uniqueness;
	}

	@Transactional
	public ProductVariant add(UUID productId, VariantData data) {
		Product product = product(productId);
		uniqueness.ensureAvailable(data.sku(), data.barcode(), null);
		ProductVariant variant = product.addVariant(data.name(), data.sku(), data.barcode(), data.price());
		products.save(product);
		return product.variant(variant.id());
	}

	@Transactional
	public ProductVariant update(UUID productId, UUID variantId, VariantData data) {
		Product product = product(productId);
		uniqueness.ensureAvailable(data.sku(), data.barcode(), variantId);
		ProductVariant variant = product.updateVariant(variantId, data.name(), data.sku(), data.barcode(),
				data.price());
		products.save(product);
		return variant;
	}

	@Transactional
	public ProductVariant activate(UUID productId, UUID variantId) {
		Product product = product(productId);
		ProductVariant variant = product.activateVariant(variantId);
		products.save(product);
		return variant;
	}

	/** Falha com 409 (LAST_ACTIVE_VARIANT) se for a última variação ativa do produto. */
	@Transactional
	public ProductVariant deactivate(UUID productId, UUID variantId) {
		Product product = product(productId);
		ProductVariant variant = product.deactivateVariant(variantId);
		products.save(product);
		return variant;
	}

	/** Soft delete (ADR-011). 409 LAST_VARIANT se for a última variação do produto. */
	@Transactional
	public void delete(UUID productId, UUID variantId) {
		Product product = product(productId);
		product.removeVariant(variantId);
		products.save(product);
	}

	@Transactional(readOnly = true)
	public ProductVariant get(UUID productId, UUID variantId) {
		return product(productId).variant(variantId);
	}

	@Transactional(readOnly = true)
	public List<ProductVariant> list(UUID productId) {
		return product(productId).variants();
	}

	private Product product(UUID id) {
		return products.findById(id).orElseThrow(() -> new NotFoundException("Produto", id));
	}

}
