package br.com.mercator.inventory;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Linha do razão de estoque. Imutável: sem setters e sem soft delete (ADR-013). quantity é o delta com
 * sinal aplicado ao saldo; resultingQuantity é o saldo logo depois.
 */
@Entity
@Table(name = "stock_movement")
class StockMovement {

	@Id
	private UUID id;

	@Column(name = "stock_item_id", nullable = false, updatable = false)
	private UUID stockItemId;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20, updatable = false)
	private MovementType type;

	@Column(nullable = false, precision = 12, scale = 3, updatable = false)
	private BigDecimal quantity;

	@Column(name = "resulting_quantity", nullable = false, precision = 12, scale = 3, updatable = false)
	private BigDecimal resultingQuantity;

	@Column(length = 200, updatable = false)
	private String reason;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	protected StockMovement() {
		// exigido pelo JPA
	}

	/** Só o StockItem cria movimentos (ele sabe o saldo). */
	static StockMovement create(UUID stockItemId, MovementType type, BigDecimal delta, BigDecimal resultingQuantity,
			String reason) {
		StockMovement m = new StockMovement();
		m.id = UUID.randomUUID();
		m.stockItemId = stockItemId;
		m.type = type;
		m.quantity = delta;
		m.resultingQuantity = resultingQuantity;
		m.reason = reason;
		m.createdAt = Instant.now();
		return m;
	}

	UUID id() {
		return id;
	}

	UUID stockItemId() {
		return stockItemId;
	}

	MovementType type() {
		return type;
	}

	BigDecimal quantity() {
		return quantity;
	}

	BigDecimal resultingQuantity() {
		return resultingQuantity;
	}

	String reason() {
		return reason;
	}

	Instant createdAt() {
		return createdAt;
	}

}
