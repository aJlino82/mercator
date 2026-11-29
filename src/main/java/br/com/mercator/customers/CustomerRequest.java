package br.com.mercator.customers;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Corpo de POST/PUT de cliente. Formatos e dígitos verificadores (telefone, e-mail, CPF) são validados
 * e normalizados no domínio; aqui só obrigatoriedade e tamanho bruto (máscaras cabem folgadas).
 */
record CustomerRequest(
		@NotBlank @Size(max = 150) String name,
		@Size(max = 30) String phone,
		@Size(max = 150) String email,
		@Size(max = 20) String document,
		@Size(max = 500) String notes) {

	CustomerData toData() {
		return new CustomerData(name, phone, email, document, notes);
	}

}
