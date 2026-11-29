package br.com.mercator.inventory;

import java.math.BigDecimal;
import java.util.UUID;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;

/** Corpo do POST de estoque. initialQuantity e minimum são opcionais (padrão zero); até 3 casas decimais. */
record CreateStockItemRequest(
		@NotNull UUID variantId,
		@DecimalMin("0") @Digits(integer = 9, fraction = 3) BigDecimal initialQuantity,
		@DecimalMin("0") @Digits(integer = 9, fraction = 3) BigDecimal minimum) {
}
