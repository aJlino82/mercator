package br.com.mercator.catalog;

import java.util.UUID;

import br.com.mercator.shared.Money;

/**
 * Dados de entrada para criar ou atualizar um produto (os controllers convertem o request nisto).
 * price, sku e barcode são opcionais e só valem na criação: descrevem a variação "Padrão".
 */
record ProductData(
		String name,
		String description,
		UUID categoryId,
		SaleUnit saleUnit,
		boolean requiresPreparation,
		Money price,
		String sku,
		String barcode) {
}
