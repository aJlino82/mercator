package br.com.mercator.customers;

/** Dados de um endereço de entrega já desembrulhados do corpo HTTP (a entidade valida e normaliza). */
record AddressData(String label, String street, String number, String complement, String district, String city,
		String state, String zipCode, String reference) {
}
