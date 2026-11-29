package br.com.mercator.inventory;

/** Tipos de movimentação. SALE só nasce da baixa por venda; a API manual não o aceita. */
enum MovementType {
	ENTRY, ADJUSTMENT, LOSS, SALE
}
