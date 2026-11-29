package br.com.mercator.customers;

import br.com.mercator.shared.Texts;
import java.time.Instant;
import java.util.UUID;

import org.hibernate.annotations.SoftDelete;
import org.hibernate.annotations.SoftDeleteType;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Endereço de entrega do cliente. Parte do aggregate Customer: só o Customer cria e altera endereços
 * (mutadores package-private), inclusive a marcação de principal.
 */
@Entity
@SoftDelete(strategy = SoftDeleteType.TIMESTAMP, columnName = "deleted_at")
@Table(name = "customer_address")
class CustomerAddress {

	@Id
	private UUID id;

	@Column(length = 50)
	private String label;

	@Column(nullable = false, length = 150)
	private String street;

	@Column(nullable = false, length = 20)
	private String number;

	@Column(length = 100)
	private String complement;

	@Column(nullable = false, length = 100)
	private String district;

	@Column(nullable = false, length = 100)
	private String city;

	@Column(nullable = false, length = 2)
	private String state;

	@Column(name = "zip_code", nullable = false, length = 8)
	private String zipCode;

	@Column(length = 200)
	private String reference;

	@Column(name = "is_primary", nullable = false)
	private boolean primary;

	@Column(name = "created_at", nullable = false)
	private Instant createdAt;

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	protected CustomerAddress() {
		// exigido pelo JPA
	}

	static CustomerAddress create(AddressData data) {
		CustomerAddress address = new CustomerAddress();
		address.id = UUID.randomUUID();
		address.createdAt = Instant.now();
		address.update(data);
		return address;
	}

	/** Único ponto onde as invariantes do endereço são checadas (criação e atualização). */
	void update(AddressData data) {
		this.label = Texts.optional(data.label(), "Rótulo do endereço", 50);
		this.street = Texts.required(data.street(), "Rua", 150);
		this.number = Texts.required(data.number(), "Número", 20);
		this.complement = Texts.optional(data.complement(), "Complemento", 100);
		this.district = Texts.required(data.district(), "Bairro", 100);
		this.city = Texts.required(data.city(), "Cidade", 100);
		this.state = CustomerFields.state(data.state());
		this.zipCode = CustomerFields.zipCode(data.zipCode());
		this.reference = Texts.optional(data.reference(), "Referência", 200);
		this.updatedAt = Instant.now();
	}

	void markPrimary(boolean primary) {
		this.primary = primary;
		this.updatedAt = Instant.now();
	}

	UUID id() {
		return id;
	}

	String label() {
		return label;
	}

	String street() {
		return street;
	}

	String number() {
		return number;
	}

	String complement() {
		return complement;
	}

	String district() {
		return district;
	}

	String city() {
		return city;
	}

	String state() {
		return state;
	}

	String zipCode() {
		return zipCode;
	}

	String reference() {
		return reference;
	}

	boolean isPrimary() {
		return primary;
	}

	Instant createdAt() {
		return createdAt;
	}

	Instant updatedAt() {
		return updatedAt;
	}

}
