package br.com.mercator.customers;

import br.com.mercator.shared.Texts;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.hibernate.annotations.Fetch;
import org.hibernate.annotations.FetchMode;
import org.hibernate.annotations.SoftDelete;
import org.hibernate.annotations.SoftDeleteType;

import br.com.mercator.shared.NotFoundException;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

/**
 * Cliente (aggregate root). Telefone, e-mail e CPF são opcionais, guardados normalizados e únicos entre
 * clientes vivos (a unicidade é checada no caso de uso e garantida por índice parcial). Os endereços só
 * mudam por aqui; há no máximo um principal (o primeiro endereço vira principal automaticamente).
 */
@Entity
@SoftDelete(strategy = SoftDeleteType.TIMESTAMP, columnName = "deleted_at")
@Table(name = "customer")
class Customer {

	@Id
	private UUID id;

	@Column(nullable = false, length = 150)
	private String name;

	@Column(length = 13)
	private String phone;

	@Column(length = 150)
	private String email;

	@Column(length = 11)
	private String document;

	@Column(length = 500)
	private String notes;

	@Column(nullable = false)
	private boolean active;

	@Column(name = "created_at", nullable = false)
	private Instant createdAt;

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	@OneToMany(cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
	@JoinColumn(name = "customer_id", nullable = false)
	@OrderBy("createdAt")
	@Fetch(FetchMode.SELECT)
	private List<CustomerAddress> addresses = new ArrayList<>();

	protected Customer() {
		// exigido pelo JPA
	}

	/** Factory: cliente nasce ativo e sem endereços. */
	static Customer create(CustomerData data) {
		Customer customer = new Customer();
		customer.id = UUID.randomUUID();
		customer.active = true;
		customer.createdAt = Instant.now();
		customer.update(data);
		return customer;
	}

	/** Atualiza os dados cadastrais (não mexe em ativo/inativo nem em endereços). */
	void update(CustomerData data) {
		this.name = Texts.required(data.name(), "Nome do cliente", 150);
		this.phone = CustomerFields.phone(data.phone());
		this.email = CustomerFields.email(data.email());
		this.document = CustomerFields.document(data.document());
		this.notes = Texts.optional(data.notes(), "Observações do cliente", 500);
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

	// ---- Endereços ----

	/** O primeiro endereço do cliente vira o principal. */
	CustomerAddress addAddress(AddressData data) {
		CustomerAddress address = CustomerAddress.create(data);
		address.markPrimary(addresses.isEmpty());
		addresses.add(address);
		this.updatedAt = Instant.now();
		return address;
	}

	CustomerAddress updateAddress(UUID addressId, AddressData data) {
		CustomerAddress address = address(addressId);
		address.update(data);
		this.updatedAt = Instant.now();
		return address;
	}

	/** Troca o principal: os demais deixam de ser (idempotente). */
	CustomerAddress markPrimaryAddress(UUID addressId) {
		CustomerAddress chosen = address(addressId);
		addresses.forEach(a -> a.markPrimary(a == chosen));
		this.updatedAt = Instant.now();
		return chosen;
	}

	/** Remove (soft delete via orphanRemoval); se era o principal, o endereço mais antigo restante assume. */
	void removeAddress(UUID addressId) {
		CustomerAddress address = address(addressId);
		boolean wasPrimary = address.isPrimary();
		addresses.remove(address);
		if (wasPrimary) {
			addresses.stream().min(Comparator.comparing(CustomerAddress::createdAt))
					.ifPresent(a -> a.markPrimary(true));
		}
		this.updatedAt = Instant.now();
	}

	Optional<CustomerAddress> findAddress(UUID addressId) {
		return addresses.stream().filter(a -> a.id().equals(addressId)).findFirst();
	}

	CustomerAddress address(UUID addressId) {
		return findAddress(addressId).orElseThrow(() -> new NotFoundException("Endereço", addressId));
	}

	List<CustomerAddress> addresses() {
		return List.copyOf(addresses);
	}

	Optional<CustomerAddress> primaryAddress() {
		return addresses.stream().filter(CustomerAddress::isPrimary).findFirst();
	}

	UUID id() {
		return id;
	}

	String name() {
		return name;
	}

	String phone() {
		return phone;
	}

	String email() {
		return email;
	}

	String document() {
		return document;
	}

	String notes() {
		return notes;
	}

	boolean isActive() {
		return active;
	}

	Instant createdAt() {
		return createdAt;
	}

	Instant updatedAt() {
		return updatedAt;
	}

}
