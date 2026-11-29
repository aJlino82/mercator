package br.com.mercator.shared;

/** Validações e normalizações de texto compartilhadas pelos módulos. */
public final class Texts {

	private Texts() {
	}

	public static String required(String value, String field, int max) {
		if (value == null || value.isBlank()) {
			throw new IllegalArgumentException(field + " é obrigatório");
		}
		return limited(value.strip(), field, max);
	}

	/** Texto opcional: em branco vira null. */
	public static String optional(String value, String field, int max) {
		if (value == null || value.isBlank()) {
			return null;
		}
		return limited(value.strip(), field, max);
	}

	/** Mantém só os dígitos; em branco (ou sem nenhum dígito) vira null. */
	public static String digitsOrNull(String value) {
		if (value == null) {
			return null;
		}
		String digits = value.replaceAll("\\D", "");
		return digits.isEmpty() ? null : digits;
	}

	private static String limited(String value, String field, int max) {
		if (value.length() > max) {
			throw new IllegalArgumentException(field + " excede " + max + " caracteres");
		}
		return value;
	}

}
