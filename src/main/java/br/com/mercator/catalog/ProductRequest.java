package br.com.mercator.catalog;

import java.math.BigDecimal;
import java.util.UUID;

import br.com.mercator.shared.Money;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import jakarta.validation.groups.Default;

/**
 * Corpo de POST/PUT de produto. price, sku e barcode são opcionais e só valem no POST: descrevem a
 * variação "Padrão" (no PUT são ignorados; use /variants). Invariantes de negócio ficam no domínio.
 */
record ProductRequest(
		@NotBlank @Size(max = 150) String name,
		@Size(max = 1000) String description,
		@NotNull UUID categoryId,
		@NotNull SaleUnit saleUnit,
		Boolean requiresPreparation,
		@NotNull(groups = ProductRequest.OnCreate.class) @DecimalMin("0.00") @Digits(integer = 10, fraction = 2) BigDecimal price,
		@Size(max = 60) String sku,
		@Size(max = 20) String barcode) {

	/** Grupo de validação do POST: regras padrão mais o preço obrigatório (zero é permitido). */
	interface OnCreate extends Default {
	}

	ProductData toData() {
		return new ProductData(name, description, categoryId, saleUnit, Boolean.TRUE.equals(requiresPreparation),
				price == null ? null : Money.of(price), sku, barcode);
	}

}
