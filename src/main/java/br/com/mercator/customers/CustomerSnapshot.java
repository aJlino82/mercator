package br.com.mercator.customers;

import java.util.UUID;

/**
 * Foto imutável do cliente para outros módulos. primaryAddress é nulo se o cliente não tem endereço
 * (cliente de balcão/retirada).
 */
public record CustomerSnapshot(
		UUID id,
		String name,
		String phone,
		String email,
		String document,
		boolean active,
		AddressSnapshot primaryAddress) {
}
