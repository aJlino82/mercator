package br.com.mercator.inventory;

/** Resposta do POST de movimentação: o movimento criado e o estoque já atualizado (com os avisos). */
record RegisteredMovementResponse(MovementResponse movement, StockItemResponse stockItem) {

	static RegisteredMovementResponse from(StockService.MovementResult r) {
		return new RegisteredMovementResponse(MovementResponse.from(r.movement()), StockItemResponse.from(r.item()));
	}

}
