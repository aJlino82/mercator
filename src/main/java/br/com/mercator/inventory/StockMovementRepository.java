package br.com.mercator.inventory;

import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

interface StockMovementRepository extends JpaRepository<StockMovement, UUID> {

	Page<StockMovement> findByStockItemId(UUID stockItemId, Pageable pageable);

}
