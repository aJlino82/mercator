package br.com.mercator.catalog;

import br.com.mercator.shared.Texts;
import java.time.Instant;
import java.util.UUID;

import org.hibernate.annotations.SoftDelete;
import org.hibernate.annotations.SoftDeleteType;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Categoria de produtos (ADR-006: anotações JPA aceitas no domínio). */
@Entity
@SoftDelete(strategy = SoftDeleteType.TIMESTAMP, columnName = "deleted_at")
@Table(name = "product_category")
class Category {

	@Id
	private UUID id;

	@Column(nullable = false, length = 100)
	private String name;

	@Column(length = 500)
	private String description;

	@Column(name = "created_at", nullable = false)
	private Instant createdAt;

	protected Category() {
		// exigido pelo JPA
	}

	private Category(String name, String description) {
		this.id = UUID.randomUUID();
		this.name = name;
		this.description = description;
		this.createdAt = Instant.now();
	}

	/** Factory: único caminho para criar uma categoria válida. */
	public static Category create(String name, String description) {
		return new Category(Texts.required(name, "Nome da categoria", 100),
				Texts.optional(description, "Descrição da categoria", 500));
	}

	public UUID id() {
		return id;
	}

	public String name() {
		return name;
	}

	public String description() {
		return description;
	}

	public Instant createdAt() {
		return createdAt;
	}

}
