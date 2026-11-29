package br.com.mercator.catalog;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

interface CategoryRepository extends JpaRepository<Category, UUID> {

	boolean existsByName(String name);

}
