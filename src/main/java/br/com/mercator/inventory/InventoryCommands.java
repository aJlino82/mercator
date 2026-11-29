package br.com.mercator.inventory;

import java.math.BigDecimal;
import java.util.UUID;

/** Contrato público de escrita do estoque: o futuro listener do módulo sales chama a baixa por aqui. */
public interface InventoryCommands {

	/**
	 * Registra uma baixa por venda (movimento SALE). Variação sem estoque controlado é ignorada; venda nunca
	 * é bloqueada, o saldo pode ficar negativo (ADR-013). Quantidade deve ser positiva.
	 */
	void registerSale(UUID variantId, BigDecimal quantity, String reason);

}
