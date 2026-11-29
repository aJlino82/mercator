package br.com.mercator.inventory;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;

/** Corpo do PUT: só o mínimo muda; o saldo muda por movimentação. */
record UpdateStockItemRequest(
		@NotNull @DecimalMin("0") @Digits(integer = 9, fraction = 3) BigDecimal minimum) {
}
