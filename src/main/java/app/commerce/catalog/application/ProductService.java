package app.commerce.catalog.application;

import java.util.Map;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import app.commerce.catalog.domain.CategoryRepository;
import app.commerce.catalog.domain.Product;
import app.commerce.catalog.domain.ProductRepository;
import app.commerce.shared.BusinessRuleException;
import app.commerce.shared.NotFoundException;
import app.commerce.shared.PageResult;

/** Casos de uso de produto. A entidade garante as invariantes; aqui ficam as regras que dependem de outros dados. */
@Service
public class ProductService {

	private final ProductRepository products;
	private final CategoryRepository categories;

	ProductService(ProductRepository products, CategoryRepository categories) {
		this.products = products;
		this.categories = categories;
	}

	@Transactional
	public Product create(ProductData data) {
		Product product = Product.create(data.name(), data.description(), data.sku(), data.categoryId(),
				data.price(), data.saleUnit(), data.requiresPreparation());
		ensureCategoryExists(product.categoryId());
		ensureSkuAvailable(product);
		return products.save(product);
	}

	@Transactional
	public Product update(UUID id, ProductData data) {
		Product product = get(id);
		product.update(data.name(), data.description(), data.sku(), data.categoryId(), data.price(),
				data.saleUnit(), data.requiresPreparation());
		ensureCategoryExists(product.categoryId());
		ensureSkuAvailable(product);
		return products.save(product);
	}

	/** Idempotente: ativar um produto já ativo não faz nada de novo. */
	@Transactional
	public Product activate(UUID id) {
		Product product = get(id);
		product.activate();
		return products.save(product);
	}

	@Transactional
	public Product deactivate(UUID id) {
		Product product = get(id);
		product.deactivate();
		return products.save(product);
	}

	/** Substitui todos os atributos descritivos do produto (PUT). */
	@Transactional
	public Product replaceAttributes(UUID id, Map<String, String> attributes) {
		Product product = get(id);
		product.replaceAttributes(attributes);
		return products.save(product);
	}

	@Transactional(readOnly = true)
	public Product get(UUID id) {
		return products.findById(id).orElseThrow(() -> new NotFoundException("Produto", id));
	}

	@Transactional(readOnly = true)
	public PageResult<Product> list(Boolean active, int page, int size) {
		return products.findPage(active, page, size);
	}

	private void ensureCategoryExists(UUID categoryId) {
		if (!categories.existsById(categoryId)) {
			throw new NotFoundException("Categoria", categoryId);
		}
	}

	private void ensureSkuAvailable(Product product) {
		if (product.sku() == null) {
			return;
		}
		products.findBySku(product.sku())
				.filter(other -> !other.id().equals(product.id()))
				.ifPresent(other -> {
					throw new BusinessRuleException("SKU_TAKEN", "Já existe produto com o SKU: " + product.sku());
				});
	}

}
