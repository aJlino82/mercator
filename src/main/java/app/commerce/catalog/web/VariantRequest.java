package app.commerce.catalog.web;

import java.math.BigDecimal;

import app.commerce.catalog.application.VariantData;
import app.commerce.shared.Money;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Corpo de POST/PUT de variação. Preço zero é permitido. */
record VariantRequest(
		@NotBlank @Size(max = 100) String name,
		@Size(max = 60) String sku,
		@NotNull @DecimalMin("0.00") @Digits(integer = 10, fraction = 2) BigDecimal price) {

	VariantData toData() {
		return new VariantData(name, sku, Money.of(price));
	}

}
