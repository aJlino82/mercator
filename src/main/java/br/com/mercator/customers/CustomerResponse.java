package br.com.mercator.customers;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Representação REST do cliente, já com os endereços. */
record CustomerResponse(
		UUID id,
		String name,
		String phone,
		String email,
		String document,
		String notes,
		boolean active,
		List<AddressResponse> addresses,
		Instant createdAt,
		Instant updatedAt) {

	static CustomerResponse from(Customer c) {
		return new CustomerResponse(c.id(), c.name(), c.phone(), c.email(), c.document(), c.notes(), c.isActive(),
				c.addresses().stream().map(AddressResponse::from).toList(), c.createdAt(), c.updatedAt());
	}

}
