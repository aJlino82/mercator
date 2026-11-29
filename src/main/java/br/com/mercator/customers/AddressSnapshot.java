package br.com.mercator.customers;

import java.util.UUID;

/** Foto imutável de um endereço de entrega (o que o pedido copia para o histórico). */
public record AddressSnapshot(
		UUID id,
		String label,
		String street,
		String number,
		String complement,
		String district,
		String city,
		String state,
		String zipCode,
		String reference) {
}
