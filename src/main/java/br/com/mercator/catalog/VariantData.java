package br.com.mercator.catalog;

import br.com.mercator.shared.Money;

/** Dados de entrada para criar ou atualizar uma variação (sku em branco = gerado/mantido; barcode opcional). */
record VariantData(String name, String sku, String barcode, Money price) {
}
