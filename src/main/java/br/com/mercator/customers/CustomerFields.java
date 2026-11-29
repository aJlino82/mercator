package br.com.mercator.customers;

import br.com.mercator.shared.Texts;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Normalização e validação dos identificadores de contato do cliente. Idempotente: aplicar duas vezes dá o
 * mesmo resultado, então o serviço pode normalizar antes de checar unicidade e a entidade normaliza de novo.
 */
final class CustomerFields {

	private static final Pattern EMAIL = Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9-]+(\\.[A-Za-z0-9-]+)+$");

	private CustomerFields() {
	}

	/** Só dígitos, 10 a 13 (DDD + número, com ou sem 55). Opcional. */
	static String phone(String raw) {
		String digits = Texts.digitsOrNull(raw);
		if (digits != null && (digits.length() < 10 || digits.length() > 13)) {
			throw new IllegalArgumentException("Telefone deve ter de 10 a 13 dígitos");
		}
		return digits;
	}

	/** Minúsculas, formato válido, até 150 caracteres. Opcional. */
	static String email(String raw) {
		String email = Texts.optional(raw, "E-mail", 150);
		if (email == null) {
			return null;
		}
		email = email.toLowerCase(Locale.ROOT);
		if (!EMAIL.matcher(email).matches()) {
			throw new IllegalArgumentException("E-mail inválido");
		}
		return email;
	}

	/** CPF só com dígitos, validado pelos dígitos verificadores. Opcional. */
	static String document(String raw) {
		String digits = Texts.digitsOrNull(raw);
		if (digits != null && !isValidCpf(digits)) {
			throw new IllegalArgumentException("CPF inválido");
		}
		return digits;
	}

	/** CEP: 8 dígitos. */
	static String zipCode(String raw) {
		String digits = Texts.digitsOrNull(raw);
		if (digits == null || digits.length() != 8) {
			throw new IllegalArgumentException("CEP deve ter 8 dígitos");
		}
		return digits;
	}

	/** UF: duas letras, maiúsculas. */
	static String state(String raw) {
		String state = Texts.required(raw, "UF", 2).toUpperCase(Locale.ROOT);
		if (!state.matches("[A-Z]{2}")) {
			throw new IllegalArgumentException("UF deve ter 2 letras");
		}
		return state;
	}

	static boolean isValidCpf(String digits) {
		if (digits.length() != 11 || digits.chars().distinct().count() == 1) {
			return false;
		}
		return check(digits, 9) == digits.charAt(9) - '0' && check(digits, 10) == digits.charAt(10) - '0';
	}

	// Dígito verificador: soma ponderada dos 'length' primeiros dígitos (pesos length+1 .. 2).
	private static int check(String digits, int length) {
		int sum = 0;
		for (int i = 0; i < length; i++) {
			sum += (digits.charAt(i) - '0') * (length + 1 - i);
		}
		int rest = (sum * 10) % 11;
		return rest == 10 ? 0 : rest;
	}

}
