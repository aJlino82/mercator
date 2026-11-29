package app.commerce.catalog.application;

import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import app.commerce.catalog.domain.Category;
import app.commerce.catalog.domain.CategoryRepository;
import app.commerce.shared.BusinessRuleException;
import app.commerce.shared.NotFoundException;

/** Casos de uso de categoria: criar e buscar por id. */
@Service
public class CategoryService {

	private final CategoryRepository categories;

	CategoryService(CategoryRepository categories) {
		this.categories = categories;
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
