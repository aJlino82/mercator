package app.commerce.catalog.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import app.commerce.shared.Money;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Variação simples de um produto (ex.: tamanho P/M/G) com preço próprio (ADR-005).
 * Parte do aggregate Product: só o Product cria e altera variações (mutadores package-private).
 */
@Entity
@Table(name = "product_variant")
public class ProductVariant {

	@Id
	private UUID id;

	@Column(nullable = false, length = 100)
	private String name;

	@Column(length = 60)
	private String sku;

	@Column(nullable = false, precision = 12, scale = 2)
	private BigDecimal price;

	@Column(nullable = false)
	private boolean active;

	@Column(name = "created_at", nullable = false)
	private Instant createdAt;

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	protected ProductVariant() {
		// exigido pelo JPA
	}

	static ProductVariant create(String name, String sku, Money price) {
		ProductVariant variant = new ProductVariant();
		variant.id = UUID.randomUUID();
		variant.active = true;
		variant.createdAt = Instant.now();
		variant.update(name, sku, price);
		return variant;
	}

	void update(String name, String sku, Money price) {
		if (price == null) {
			throw new IllegalArgumentException("Preço da variação é obrigatório");
		}
		this.name = Texts.required(name, "Nome da variação", 100);
		this.sku = Texts.optional(sku, "SKU da variação", 60);
		this.price = price.amount();
		this.updatedAt = Instant.now();
	}

	void activate() {
		this.active = true;
		this.updatedAt = Instant.now();
	}

	void deactivate() {
		this.active = false;
		this.updatedAt = Instant.now();
	}

	public UUID id() {
		return id;
	}

	public String name() {
		return name;
	}

	public String sku() {
		return sku;
	}

	public Money price() {
		return Money.of(price);
	}

	public boolean isActive() {
		return active;
	}

	public Instant createdAt() {
		return createdAt;
	}

	public Instant updatedAt() {
		return updatedAt;
	}

}
