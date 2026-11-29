package br.com.mercator.catalog;

import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.mercator.shared.BusinessRuleException;
import br.com.mercator.shared.NotFoundException;

/** Casos de uso de categoria: criar e buscar por id. */
@Service
class CategoryService {

	private final CategoryRepository categories;
	private final ProductRepository products;

	CategoryService(CategoryRepository categories, ProductRepository products) {
		this.categories = categories;
		this.products = products;
	}

	/** Soft delete (ADR-011). 409 CATEGORY_HAS_PRODUCTS se ainda houver produtos vivos. */
	@Transactional
	public void delete(UUID id) {
		Category category = get(id);
		if (products.existsByCategoryId(id)) {
			throw new BusinessRuleException("CATEGORY_HAS_PRODUCTS",
					"Não é possível excluir categoria que ainda tem produtos");
		}
		categories.delete(category);
	}

	@Transactional
	public Category create(String name, String description) {
		Category category = Category.create(name, description);
		if (categories.existsByName(category.name())) {
			throw new BusinessRuleException("CATEGORY_NAME_TAKEN", "Já existe categoria com o nome: " + category.name());
		}
		return categories.save(category);
	}

	@Transactional(readOnly = true)
	public Category get(UUID id) {
		return categories.findById(id).orElseThrow(() -> new NotFoundException("Categoria", id));
	}

}
