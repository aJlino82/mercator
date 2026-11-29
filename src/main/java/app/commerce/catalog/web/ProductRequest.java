package app.commerce.catalog.web;

import java.math.BigDecimal;
import java.util.UUID;

import app.commerce.catalog.SaleUnit;
import app.commerce.catalog.application.ProductData;
import app.commerce.shared.Money;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Corpo de POST/PUT de produto. Validação de formato aqui; invariantes de negócio ficam no domínio. */
record ProductRequest(
		@NotBlank @Size(max = 150) String name,
		@Size(max = 1000) String description,
		@Size(max = 60) String sku,
		@NotNull UUID categoryId,
		@NotNull @DecimalMin("0.00") @Digits(integer = 10, fraction = 2) BigDecimal price,
		@NotNull SaleUnit saleUnit,
		boolean requiresPreparation) {

	ProductData toData() {
		return new ProductData(name, description, sku, categoryId, Money.of(price), saleUnit, requiresPreparation);
	}

}
