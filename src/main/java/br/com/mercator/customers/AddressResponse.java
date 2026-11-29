package br.com.mercator.customers;

import java.time.Instant;
import java.util.UUID;

/** Representação REST do endereço (a entidade nunca é serializada). */
record AddressResponse(
		UUID id,
		String label,
		String street,
		String number,
		String complement,
		String district,
		String city,
		String state,
		String zipCode,
		String reference,
		boolean primary,
		Instant createdAt,
		Instant updatedAt) {

	static AddressResponse from(CustomerAddress a) {
		return new AddressResponse(a.id(), a.label(), a.street(), a.number(), a.complement(), a.district(),
				a.city(), a.state(), a.zipCode(), a.reference(), a.isPrimary(), a.createdAt(), a.updatedAt());
	}

}
