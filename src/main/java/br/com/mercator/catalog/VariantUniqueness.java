package br.com.mercator.catalog;

import java.util.UUID;

import org.springframework.stereotype.Component;

import br.com.mercator.shared.BusinessRuleException;

/**
 * Regra global (precisa do banco): SKU e código de barras únicos entre todas as variações.
 * Chamada ANTES de mexer no aggregate (senão o auto-flush do Hibernate gravaria a variação nova e o índice
 * estouraria antes da regra). SKU gerado pelo sistema não é checado aqui; o índice único é a rede de segurança.
 */
@Component
class VariantUniqueness {

	private final ProductRepository products;

	VariantUniqueness(ProductRepository products) {
		this.products = products;
	}

	/** exceptVariantId: a própria variação em edição; nulo quando é uma variação nova. */
	void ensureAvailable(String sku, String barcode, UUID exceptVariantId) {
		UUID except = exceptVariantId == null ? UUID.randomUUID() : exceptVariantId;
		if (hasText(sku) && products.variantSkuTaken(sku.strip(), except)) {
			throw new BusinessRuleException("SKU_TAKEN", "Já existe variação com o SKU: " + sku.strip());
		}
		if (hasText(barcode) && products.variantBarcodeTaken(barcode.strip(), except)) {
			throw new BusinessRuleException("BARCODE_TAKEN",
					"Já existe variação com o código de barras: " + barcode.strip());
		}
	}

	private static boolean hasText(String value) {
		return value != null && !value.isBlank();
	}

}
