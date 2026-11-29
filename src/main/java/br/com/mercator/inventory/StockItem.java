package br.com.mercator.inventory;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

import org.hibernate.annotations.SoftDelete;
import org.hibernate.annotations.SoftDeleteType;
import org.springframework.data.domain.AfterDomainEventPublication;
import org.springframework.data.domain.DomainEvents;

import br.com.mercator.inventory.events.StockBelowMinimum;
import br.com.mercator.shared.Texts;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import jakarta.persistence.Version;

/**
 * Estoque de uma variação (aggregate root). O saldo só muda por {@link #register}, que devolve o movimento
 * do razão. Saldo negativo é permitido (ADR-013). Quando o saldo cruza o mínimo para baixo, a entidade
 * registra o evento {@link StockBelowMinimum}, publicado pelo Spring Data no save.
 */
@Entity
@SoftDelete(strategy = SoftDeleteType.TIMESTAMP, columnName = "deleted_at")
@Table(name = "stock_item")
class StockItem {

	private static final int SCALE = 3;

	@Id
	private UUID id;

	@Column(name = "variant_id", nullable = false, updatable = false)
	private UUID variantId;

	@Column(nullable = false, precision = 12, scale = 3)
	private BigDecimal quantity;

	@Column(nullable = false, precision = 12, scale = 3)
	private BigDecimal minimum;

	@Version
	private long version;

	@Column(name = "created_at", nullable = false)
	private Instant createdAt;

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	@Transient
	private List<Object> events = new ArrayList<>();

	protected StockItem() {
		// exigido pelo JPA
	}

	/** Factory: nasce com saldo zero; o saldo inicial entra como movimento ENTRY. minimum nulo vale zero. */
	static StockItem create(UUID variantId, BigDecimal minimum) {
		if (variantId == null) {
			throw new IllegalArgumentException("Variação é obrigatória");
		}
		StockItem item = new StockItem();
		item.id = UUID.randomUUID();
		item.variantId = variantId;
		item.quantity = BigDecimal.ZERO.setScale(SCALE);
		item.minimum = minimumOf(minimum);
		item.createdAt = Instant.now();
		item.updatedAt = item.createdAt;
		return item;
	}

	void changeMinimum(BigDecimal minimum) {
		this.minimum = minimumOf(minimum);
		this.updatedAt = Instant.now();
	}

	/**
	 * Aplica uma movimentação. ENTRY soma; LOSS e SALE subtraem (quantidade positiva); ADJUSTMENT recebe a
	 * contagem física (zero ou mais) e registra a diferença para o saldo. Devolve o movimento do razão.
	 */
	StockMovement register(MovementType type, BigDecimal amount, String reason) {
		if (type == null) {
			throw new IllegalArgumentException("Tipo da movimentação é obrigatório");
		}
		BigDecimal value = scaled(amount, "Quantidade");
		String cleanReason = Texts.optional(reason, "Motivo", 200);
		BigDecimal delta = switch (type) {
			case ENTRY -> positive(value);
			case LOSS, SALE -> positive(value).negate();
			case ADJUSTMENT -> nonNegative(value, "Contagem").subtract(quantity);
		};
		BigDecimal before = quantity;
		this.quantity = before.add(delta);
		this.updatedAt = Instant.now();
		if (before.compareTo(minimum) >= 0 && belowMinimum()) {
			events.add(new StockBelowMinimum(id, variantId, quantity, minimum, updatedAt));
		}
		return StockMovement.create(id, type, delta, quantity, cleanReason);
	}

	boolean negative() {
		return quantity.signum() < 0;
	}

	/** Saldo estritamente menor que o mínimo. */
	boolean belowMinimum() {
		return quantity.compareTo(minimum) < 0;
	}

	/** Eventos pendentes; o Spring Data os publica no save e depois manda limpar. */
	@DomainEvents
	Collection<Object> events() {
		return List.copyOf(events);
	}

	@AfterDomainEventPublication
	void clearEvents() {
		events.clear();
	}

	private static BigDecimal minimumOf(BigDecimal minimum) {
		return minimum == null ? BigDecimal.ZERO.setScale(SCALE) : nonNegative(scaled(minimum, "Mínimo"), "Mínimo");
	}

	/** Aceita até 3 casas decimais e cabe em numeric(12,3); normaliza para escala 3. */
	private static BigDecimal scaled(BigDecimal value, String field) {
		if (value == null) {
			throw new IllegalArgumentException(field + " é obrigatória");
		}
		if (value.stripTrailingZeros().scale() > SCALE) {
			throw new IllegalArgumentException(field + " aceita no máximo 3 casas decimais");
		}
		BigDecimal result = value.setScale(SCALE);
		if (result.precision() > 12) {
			throw new IllegalArgumentException(field + " excede o limite permitido");
		}
		return result;
	}

	private static BigDecimal positive(BigDecimal value) {
		if (value.signum() <= 0) {
			throw new IllegalArgumentException("Quantidade deve ser maior que zero");
		}
		return value;
	}

	private static BigDecimal nonNegative(BigDecimal value, String field) {
		if (value.signum() < 0) {
			throw new IllegalArgumentException(field + " não pode ser negativa");
		}
		return value;
	}

	UUID id() {
		return id;
	}

	UUID variantId() {
		return variantId;
	}

	BigDecimal quantity() {
		return quantity;
	}

	BigDecimal minimum() {
		return minimum;
	}

	Instant createdAt() {
		return createdAt;
	}

	Instant updatedAt() {
		return updatedAt;
	}

}
