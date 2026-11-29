package br.com.mercator.catalog;

import br.com.mercator.shared.Texts;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import org.hibernate.annotations.SoftDelete;
import org.hibernate.annotations.SoftDeleteType;

import br.com.mercator.shared.Money;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Variação vendável de um produto (ADR-005/010): carrega SKU, código de barras opcional e preço.
 * Parte do aggregate Product: só o Product cria e altera variações (mutadores package-private).
 */
@Entity
@SoftDelete(strategy = SoftDeleteType.TIMESTAMP, columnName = "deleted_at")
@Table(name = "product_variant")
class ProductVariant {

	@Id
	private UUID id;

	@Column(nullable = false, length = 100)
	private String name;

	@Column(nullable = false, length = 60)
	private String sku;

	@Column(length = 20)
	private String barcode;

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

	/**
	 * SKU em branco vira um SKU gerado ("SKU-" + 8 hex maiúsculos de um UUID aleatório).
	 * A unicidade global é checada no caso de uso e garantida pelo índice.
	 */
	static ProductVariant create(String name, String sku, String barcode, Money price) {
		ProductVariant variant = new ProductVariant();
		variant.id = UUID.randomUUID();
		variant.active = true;
		variant.createdAt = Instant.now();
		variant.sku = generateSku();
		variant.update(name, sku, barcode, price);
		return variant;
	}

	/** SKU em branco mantém o atual; código de barras em branco limpa (PUT substitui). */
	void update(String name, String sku, String barcode, Money price) {
		if (price == null) {
			throw new IllegalArgumentException("Preço da variação é obrigatório");
		}
		this.name = Texts.required(name, "Nome da variação", 100);
		String newSku = Texts.optional(sku, "SKU da variação", 60);
		if (newSku != null) {
			this.sku = newSku;
		}
		this.barcode = Texts.optional(barcode, "Código de barras", 20);
		this.price = price.amount();
		this.updatedAt = Instant.now();
	}

	private static String generateSku() {
		return "SKU-" + UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase();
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

	public String barcode() {
		return barcode;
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
