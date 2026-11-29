package br.com.mercator.inventory;

import java.math.BigDecimal;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Corpo do POST de movimentação. quantity é a quantidade movida (ENTRY, LOSS: positiva) ou a contagem física
 * (ADJUSTMENT: zero ou mais). Os limites por tipo ficam no domínio.
 */
record MovementRequest(
		@NotNull MovementType type,
		@NotNull @Digits(integer = 9, fraction = 3) BigDecimal quantity,
		@Size(max = 200) String reason) {

	/** SALE é registrado só pela baixa de venda, nunca pela API. */
	MovementType manualType() {
		if (type == MovementType.SALE) {
			throw new IllegalArgumentException("Movimentação SALE é registrada apenas pelas vendas");
		}
		return type;
	}

}
