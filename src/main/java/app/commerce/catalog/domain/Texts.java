package app.commerce.catalog.domain;

/** Validações de texto compartilhadas pelas entidades do catálogo. */
final class Texts {

	private Texts() {
	}

	static String required(String value, String field, int max) {
		if (value == null || value.isBlank()) {
			throw new IllegalArgumentException(field + " é obrigatório");
		}
		return limited(value.strip(), field, max);
	}

	/** Texto opcional: em branco vira null. */
	static String optional(String value, String field, int max) {
		if (value == null || value.isBlank()) {
			return null;
		}
		return limited(value.strip(), field, max);
	}

	private static String limited(String value, String field, int max) {
		if (value.length() > max) {
			throw new IllegalArgumentException(field + " excede " + max + " caracteres");
		}
		return value;
	}

}
