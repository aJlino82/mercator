package app.commerce.catalog.application;

import app.commerce.shared.Money;

/** Dados de entrada para criar ou atualizar uma variação. */
public record VariantData(String name, String sku, Money price) {
}
