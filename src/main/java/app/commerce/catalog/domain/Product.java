package app.commerce.catalog.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import app.commerce.catalog.SaleUnit;
import app.commerce.shared.Money;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Produto genérico (ADR-005). Toda mudança passa por métodos de intenção que garantem as invariantes.
 * O preço é guardado como BigDecimal (coluna numeric(12,2)) e exposto como Money.
 * Variações e atributos livres ficam para um próximo passo.
 */
@Entity
@Table(name = "product")
public class Product {

	@Id
	private UUID id;

	@Column(name = "category_id", nullable = false)
	private UUID categoryId;

	@Column(nullable = false, length = 150)
	private String name;

	@Column(length = 1000)
	private String description;

	@Column(length = 60)
	private String sku;

	@Column(nullable = false, precision = 12, scale = 2)
	private BigDecimal price;

	@Enumerated(EnumType.STRING)
	@Column(name = "sale_unit", nullable = false, length = 20)
	private SaleUnit saleUnit;

	@Column(nullable = false)
	private boolean active;

	@Column(name = "requires_preparation", nullable = false)
	private boolean requiresPreparation;

	@Column(name = "created_at", nullable = false)
	private Instant createdAt;

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	protected Product() {
		// exigido pelo JPA
	}

	/** Factory: produto nasce ativo. */
	public static Product create(String name, String description, String sku, UUID categoryId, Money price,
			SaleUnit saleUnit, boolean requiresPreparation) {
		Product product = new Product();
		product.id = UUID.randomUUID();
		product.active = true;
		product.createdAt = Instant.now();
		product.change(name, description, sku, categoryId, price, saleUnit, requiresPreparation);
		return product;
	}

	/** Atualiza os dados cadastrais (não mexe em ativo/inativo). */
	public void update(String name, String description, String sku, UUID categoryId, Money price,
			SaleUnit saleUnit, boolean requiresPreparation) {
		change(name, description, sku, categoryId, price, saleUnit, requiresPreparation);
	}

	public void activate() {
		this.active = true;
		this.updatedAt = Instant.now();
	}

	public void deactivate() {
		this.active = false;
		this.updatedAt = Instant.now();
	}

	// Único ponto onde as invariantes são checadas (criação e atualização).
	private void change(String name, String description, String sku, UUID categoryId, Money price,
			SaleUnit saleUnit, boolean requiresPreparation) {
		if (categoryId == null) {
			throw new IllegalArgumentException("Categoria é obrigatória");
		}
		if (price == null) {
			throw new IllegalArgumentException("Preço é obrigatório");
		}
		if (saleUnit == null) {
			throw new IllegalArgumentException("Unidade de venda é obrigatória");
		}
		this.name = Texts.required(name, "Nome do produto", 150);
		this.description = Texts.optional(description, "Descrição do produto", 1000);
		this.sku = Texts.optional(sku, "SKU", 60);
		this.categoryId = categoryId;
		this.price = price.amount();
		this.saleUnit = saleUnit;
		this.requiresPreparation = requiresPreparation;
		this.updatedAt = Instant.now();
	}

	public UUID id() {
		return id;
	}

	public UUID categoryId() {
		return categoryId;
	}

	public String name() {
		return name;
	}

	public String description() {
		return description;
	}

	public String sku() {
		return sku;
	}

	public Money price() {
		return Money.of(price);
	}

	public SaleUnit saleUnit() {
		return saleUnit;
	}

	public boolean isActive() {
		return active;
	}

	public boolean requiresPreparation() {
		return requiresPreparation;
	}

	public Instant createdAt() {
		return createdAt;
	}

	public Instant updatedAt() {
		return updatedAt;
	}

}
