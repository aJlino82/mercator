package br.com.mercator.inventory;

import java.math.BigDecimal;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.mercator.catalog.CatalogQueries;
import br.com.mercator.shared.BusinessRuleException;
import br.com.mercator.shared.NotFoundException;
import br.com.mercator.shared.PageResult;
import br.com.mercator.shared.PageResult.PageMetadata;

/**
 * Casos de uso de estoque. A entidade garante saldo e eventos; aqui ficam a validação da variação (via API
 * pública do catalog) e a unicidade por variação (precisa do banco). Também é a porta de baixa por venda.
 */
@Service
class StockService implements InventoryCommands {

	private final StockItemRepository items;
	private final StockMovementRepository movements;
	private final CatalogQueries catalog;

	StockService(StockItemRepository items, StockMovementRepository movements, CatalogQueries catalog) {
		this.items = items;
		this.movements = movements;
		this.catalog = catalog;
	}

	/** Começa a controlar a variação; saldo inicial positivo vira um movimento ENTRY. */
	@Transactional
	public StockItem create(UUID variantId, BigDecimal initialQuantity, BigDecimal minimum) {
		if (initialQuantity != null && initialQuantity.signum() < 0) {
			throw new IllegalArgumentException("Quantidade inicial não pode ser negativa");
		}
		if (!catalog.variantExists(variantId)) {
			throw new NotFoundException("Variação", variantId);
		}
		if (items.existsByVariantId(variantId)) {
			throw new BusinessRuleException("STOCK_ITEM_EXISTS", "A variação já tem estoque controlado: " + variantId);
		}
		StockItem item = StockItem.create(variantId, minimum);
		StockMovement initial = initialQuantity == null || initialQuantity.signum() == 0 ? null
				: item.register(MovementType.ENTRY, initialQuantity, "Saldo inicial");
		items.save(item);
		if (initial != null) {
			movements.save(initial);
		}
		return item;
	}

	@Transactional(readOnly = true)
	public StockItem get(UUID id) {
		return items.findById(id).orElseThrow(() -> new NotFoundException("Item de estoque", id));
	}

	@Transactional(readOnly = true)
	public PageResult<StockItem> list(UUID variantId, Boolean belowMinimum, int page, int size) {
		Specification<StockItem> spec = (root, query, cb) -> cb.conjunction();
		if (variantId != null) {
			spec = spec.and((root, query, cb) -> cb.equal(root.get("variantId"), variantId));
		}
		if (belowMinimum != null) {
			spec = spec.and((root, query, cb) -> belowMinimum
					? cb.lessThan(root.<BigDecimal>get("quantity"), root.<BigDecimal>get("minimum"))
					: cb.greaterThanOrEqualTo(root.<BigDecimal>get("quantity"), root.<BigDecimal>get("minimum")));
		}
		Page<StockItem> result = items.findAll(spec, PageRequest.of(page, size, Sort.by("createdAt", "id")));
		return new PageResult<>(result.getContent(), metadata(result));
	}

	@Transactional
	public StockItem updateMinimum(UUID id, BigDecimal minimum) {
		StockItem item = get(id);
		item.changeMinimum(minimum);
		return items.save(item);
	}

	/** Soft delete (ADR-011): para de controlar; o razão fica. A variação pode ganhar novo item depois. */
	@Transactional
	public void delete(UUID id) {
		items.delete(get(id));
	}

	/** Movimentação manual (ENTRY, ADJUSTMENT, LOSS; SALE é barrado na API). */
	@Transactional
	public MovementResult register(UUID id, MovementType type, BigDecimal quantity, String reason) {
		StockItem item = get(id);
		StockMovement movement = item.register(type, quantity, reason);
		items.save(item);
		movements.save(movement);
		return new MovementResult(item, movement);
	}

	@Transactional(readOnly = true)
	public PageResult<StockMovement> listMovements(UUID id, int page, int size) {
		get(id);
		Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt").and(Sort.by("id")));
		Page<StockMovement> result = movements.findByStockItemId(id, pageable);
		return new PageResult<>(result.getContent(), metadata(result));
	}

	@Override
	@Transactional
	public void registerSale(UUID variantId, BigDecimal quantity, String reason) {
		items.findByVariantId(variantId).ifPresent(item -> {
			StockMovement movement = item.register(MovementType.SALE, quantity, reason);
			items.save(item);
			movements.save(movement);
		});
	}

	private static PageMetadata metadata(Page<?> page) {
		return new PageMetadata(page.getSize(), page.getNumber(), page.getTotalElements(), page.getTotalPages());
	}

	/** Item já atualizado e o movimento registrado. */
	record MovementResult(StockItem item, StockMovement movement) {
	}

}
