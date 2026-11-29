package app.commerce.catalog.infrastructure;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import app.commerce.catalog.domain.Product;

/** Detalhe do Spring Data: invisível fora da infrastructure (o domínio só conhece ProductRepository). */
interface ProductJpaRepository extends JpaRepository<Product, UUID> {

	Page<Product> findByActive(boolean active, Pageable pageable);

	Optional<Product> findBySku(String sku);

}
