package app.commerce.catalog.infrastructure;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import app.commerce.catalog.domain.Category;

interface CategoryJpaRepository extends JpaRepository<Category, UUID> {

	boolean existsByName(String name);

}
