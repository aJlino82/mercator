package br.com.mercator.customers;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Corpo de POST/PUT de endereço. O principal não vem aqui: use PUT .../addresses/{id}/primary. */
record AddressRequest(
		@Size(max = 50) String label,
		@NotBlank @Size(max = 150) String street,
		@NotBlank @Size(max = 20) String number,
		@Size(max = 100) String complement,
		@NotBlank @Size(max = 100) String district,
		@NotBlank @Size(max = 100) String city,
		@NotBlank @Size(max = 2) String state,
		@NotBlank @Size(max = 12) String zipCode,
		@Size(max = 200) String reference) {

	AddressData toData() {
		return new AddressData(label, street, number, complement, district, city, state, zipCode, reference);
	}

}
