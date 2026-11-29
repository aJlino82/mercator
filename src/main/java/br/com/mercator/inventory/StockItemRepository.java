package br.com.mercator.inventory;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

/** Consultas só veem itens vivos (o @SoftDelete filtra deleted_at). */
interface StockItemRepository extends JpaRepository<StockItem, UUID>, JpaSpecificationExecutor<StockItem> {

	boolean existsByVariantId(UUID variantId);

	Optional<StockItem> findByVariantId(UUID variantId);

}
