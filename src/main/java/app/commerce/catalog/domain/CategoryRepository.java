package app.commerce.catalog.domain;

import java.util.Optional;
import java.util.UUID;

/** Porta de persistência de categorias. */
public interface CategoryRepository {

	Category save(Category category);

	Optional<Category> findById(UUID id);

	boolean existsById(UUID id);

	boolean existsByName(String name);

}
