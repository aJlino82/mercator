package br.com.mercator.catalog;

import java.util.Map;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.mercator.shared.NotFoundException;
import br.com.mercator.shared.PageResult;
import br.com.mercator.shared.PageResult.PageMetadata;

/** Casos de uso de produto. A entidade garante as invariantes; aqui ficam as regras que dependem de outros dados. */
@Service
class ProductService {

	private final ProductRepository products;
	private final CategoryRepository categories;
	private final VariantUniqueness uniqueness;

	ProductService(ProductRepository products, CategoryRepository categories, VariantUniqueness uniqueness) {
		this.products = products;
		this.categories = categories;
		this.uniqueness = uniqueness;
	}

	/** Cria o produto já com a variação "Padrão" (price/sku/barcode de data); SKU e barcode globalmente únicos. */
	@Transactional
	public Product create(ProductData data) {
		uniqueness.ensureAvailable(data.sku(), data.barcode(), null);
		Product product = Product.create(data.name(), data.description(), data.categoryId(), data.saleUnit(),
				data.requiresPreparation(), data.price(), data.sku(), data.barcode());
		ensureCategoryExists(product.categoryId());
		return products.save(product);
	}

	/** Atualiza só dados do produto; preço/SKU/barcode de data são ignorados (pertencem às variações). */
	@Transactional
	public Product update(UUID id, ProductData data) {
		Product product = get(id);
		product.update(data.name(), data.description(), data.categoryId(), data.saleUnit(),
				data.requiresPreparation());
		ensureCategoryExists(product.categoryId());
		return products.save(product);
	}

	/** Soft delete (ADR-011): exclui o produto e suas variações. */
	@Transactional
	public void delete(UUID id) {
		products.delete(get(id));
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
		Pageable pageable = PageRequest.of(page, size, Sort.by("name"));
		Page<Product> result = active == null ? products.findAll(pageable) : products.findByActive(active, pageable);
		return new PageResult<>(result.getContent(),
				new PageMetadata(result.getSize(), result.getNumber(), result.getTotalElements(), result.getTotalPages()));
	}

	private void ensureCategoryExists(UUID categoryId) {
		if (!categories.existsById(categoryId)) {
			throw new NotFoundException("Categoria", categoryId);
		}
	}

}
