package app.commerce.catalog.infrastructure;

import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Repository;

import app.commerce.catalog.domain.Category;
import app.commerce.catalog.domain.CategoryRepository;

@Repository
class JpaCategoryRepository implements CategoryRepository {

	private final CategoryJpaRepository jpa;

	JpaCategoryRepository(CategoryJpaRepository jpa) {
		this.jpa = jpa;
	}

	@Override
	public Category save(Category category) {
		return jpa.save(category);
	}

	@Override
	public Optional<Category> findById(UUID id) {
		return jpa.findById(id);
	}

	@Override
	public boolean existsById(UUID id) {
		return jpa.existsById(id);
	}

	@Override
	public boolean existsByName(String name) {
		return jpa.existsByName(name);
	}

}
