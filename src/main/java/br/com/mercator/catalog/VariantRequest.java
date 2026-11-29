package br.com.mercator.catalog;

import java.math.BigDecimal;

import br.com.mercator.shared.Money;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Corpo de POST/PUT de variação. Preço zero é permitido; sku em branco é gerado (POST) ou mantido (PUT). */
record VariantRequest(
		@NotBlank @Size(max = 100) String name,
		@Size(max = 60) String sku,
		@Size(max = 20) String barcode,
		@NotNull @DecimalMin("0.00") @Digits(integer = 10, fraction = 2) BigDecimal price) {

	VariantData toData() {
		return new VariantData(name, sku, barcode, Money.of(price));
	}

}
