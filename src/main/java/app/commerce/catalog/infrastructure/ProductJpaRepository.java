package app.commerce.catalog.infrastructure;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import app.commerce.catalog.domain.Product;

/** Detalhe do Spring Data: invisível fora da infrastructure (o domínio só conhece ProductRepository). */
interface ProductJpaRepository extends JpaRepository<Product, UUID> {

	Page<Product> findByActive(boolean active, Pageable pageable);

	Optional<Product> findBySku(String sku);

	@Query("select count(v) > 0 from ProductVariant v where v.sku = :sku and v.id <> :exceptId")
	boolean existsVariantSku(@Param("sku") String sku, @Param("exceptId") UUID exceptId);

}
