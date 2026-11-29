package app.commerce.catalog.application;

import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import app.commerce.catalog.domain.Product;
import app.commerce.catalog.domain.ProductRepository;
import app.commerce.catalog.domain.ProductVariant;
import app.commerce.shared.BusinessRuleException;
import app.commerce.shared.NotFoundException;

/** Casos de uso de variação. Tudo passa pelo aggregate Product; aqui só a regra de SKU único (precisa do banco). */
@Service
public class ProductVariantService {

	private final ProductRepository products;

	ProductVariantService(ProductRepository products) {
		this.products = products;
	}

	@Transactional
	public ProductVariant add(UUID productId, VariantData data) {
		Product product = product(productId);
		ProductVariant variant = product.addVariant(data.name(), data.sku(), data.price());
		ensureSkuAvailable(variant);
		products.save(product);
		return product.variant(variant.id());
	}

	@Transactional
	public ProductVariant update(UUID productId, UUID variantId, VariantData data) {
		Product product = product(productId);
		ProductVariant variant = product.updateVariant(variantId, data.name(), data.sku(), data.price());
		ensureSkuAvailable(variant);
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

	@Transactional
	public ProductVariant deactivate(UUID productId, UUID variantId) {
		Product product = product(productId);
		ProductVariant variant = product.deactivateVariant(variantId);
		products.save(product);
		return variant;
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

	private void ensureSkuAvailable(ProductVariant variant) {
		if (variant.sku() != null && products.variantSkuTaken(variant.sku(), variant.id())) {
			throw new BusinessRuleException("SKU_TAKEN", "Já existe variação com o SKU: " + variant.sku());
		}
	}

}
