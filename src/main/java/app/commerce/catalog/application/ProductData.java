package app.commerce.catalog.application;

import java.util.UUID;

import app.commerce.catalog.SaleUnit;
import app.commerce.shared.Money;

/** Dados de entrada para criar ou atualizar um produto (os controllers convertem o request nisto). */
public record ProductData(
		String name,
		String description,
		String sku,
		UUID categoryId,
		Money price,
		SaleUnit saleUnit,
		boolean requiresPreparation) {
}
