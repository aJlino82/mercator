package app.commerce.catalog.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.UUID;

import org.hibernate.annotations.Fetch;
import org.hibernate.annotations.FetchMode;

import app.commerce.catalog.SaleUnit;
import app.commerce.shared.BusinessRuleException;
import app.commerce.shared.Money;
import app.commerce.shared.NotFoundException;
import jakarta.persistence.CascadeType;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.MapKeyColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

/**
 * Produto genérico (ADR-005). Toda mudança passa por métodos de intenção que garantem as invariantes.
 * O preço é guardado como BigDecimal (coluna numeric(12,2)) e exposto como Money.
 * Aggregate root: variações (preço próprio) e atributos descritivos só mudam por aqui.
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

	@OneToMany(cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
	@JoinColumn(name = "product_id", nullable = false)
	@OrderBy("name")
	@Fetch(FetchMode.SELECT)
	private List<ProductVariant> variants = new ArrayList<>();

	@ElementCollection(fetch = FetchType.EAGER)
	@CollectionTable(name = "product_attribute", joinColumns = @JoinColumn(name = "product_id"))
	@MapKeyColumn(name = "attr_key", length = 60)
	@Column(name = "attr_value", nullable = false, length = 200)
	@Fetch(FetchMode.SELECT)
	private Map<String, String> attributes = new LinkedHashMap<>();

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

	// ---- Variações ----

	/** Nome da variação é único dentro do produto (sem diferenciar maiúsculas). */
	public ProductVariant addVariant(String name, String sku, Money price) {
		ProductVariant variant = ProductVariant.create(name, sku, price);
		ensureVariantNameFree(variant.name(), null);
		variants.add(variant);
		this.updatedAt = Instant.now();
		return variant;
	}

	public ProductVariant updateVariant(UUID variantId, String name, String sku, Money price) {
		ProductVariant variant = variant(variantId);
		variant.update(name, sku, price);
		ensureVariantNameFree(variant.name(), variantId);
		this.updatedAt = Instant.now();
		return variant;
	}

	public ProductVariant activateVariant(UUID variantId) {
		ProductVariant variant = variant(variantId);
		variant.activate();
		this.updatedAt = Instant.now();
		return variant;
	}

	public ProductVariant deactivateVariant(UUID variantId) {
		ProductVariant variant = variant(variantId);
		variant.deactivate();
		this.updatedAt = Instant.now();
		return variant;
	}

	public Optional<ProductVariant> findVariant(UUID variantId) {
		return variants.stream().filter(v -> v.id().equals(variantId)).findFirst();
	}

	public ProductVariant variant(UUID variantId) {
		return findVariant(variantId).orElseThrow(() -> new NotFoundException("Variação", variantId));
	}

	public List<ProductVariant> variants() {
		return List.copyOf(variants);
	}

	private void ensureVariantNameFree(String name, UUID exceptId) {
		boolean taken = variants.stream()
				.anyMatch(v -> !v.id().equals(exceptId) && v.name().equalsIgnoreCase(name));
		if (taken) {
			throw new BusinessRuleException("VARIANT_NAME_TAKEN", "Já existe variação com o nome: " + name);
		}
	}

	// ---- Atributos descritivos (nenhuma regra de negócio lê isto) ----

	/** Substitui o conjunto inteiro (PUT). Chave e valor obrigatórios; chaves repetidas (sem diferenciar caixa) são rejeitadas. */
	public void replaceAttributes(Map<String, String> newAttributes) {
		Map<String, String> clean = new LinkedHashMap<>();
		if (newAttributes != null) {
			newAttributes.forEach((key, value) -> {
				String k = Texts.required(key, "Chave do atributo", 60);
				String v = Texts.required(value, "Valor do atributo", 200);
				if (clean.keySet().stream().anyMatch(existing -> existing.equalsIgnoreCase(k))) {
					throw new IllegalArgumentException("Atributo repetido: " + k);
				}
				clean.put(k, v);
			});
		}
		this.attributes.clear();
		this.attributes.putAll(clean);
		this.updatedAt = Instant.now();
	}

	public Map<String, String> attributes() {
		return Collections.unmodifiableMap(new TreeMap<>(attributes));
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
