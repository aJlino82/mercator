package br.com.mercator.inventory;

import java.net.URI;
import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import br.com.mercator.shared.PageResult;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

/** REST nível 2 (ADR-007). O saldo só muda por movimentações; PUT altera apenas o mínimo. */
@RestController
@RequestMapping("/api/v1/stock-items")
class StockItemController {

	private final StockService service;

	StockItemController(StockService service) {
		this.service = service;
	}

	@PostMapping
	ResponseEntity<StockItemResponse> create(@Valid @RequestBody CreateStockItemRequest request) {
		StockItem item = service.create(request.variantId(), request.initialQuantity(), request.minimum());
		URI location = ServletUriComponentsBuilder.fromCurrentRequest()
				.path("/{id}").buildAndExpand(item.id()).toUri();
		return ResponseEntity.created(location).body(StockItemResponse.from(item));
	}

	/** Ordenação fixa por data de criação no MVP. */
	@GetMapping
	PageResult<StockItemResponse> list(
			@RequestParam(required = false) UUID variantId,
			@RequestParam(required = false) Boolean belowMinimum,
			@RequestParam(defaultValue = "0") @Min(0) int page,
			@RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
		return service.list(variantId, belowMinimum, page, size).map(StockItemResponse::from);
	}

	@GetMapping("/{id}")
	StockItemResponse get(@PathVariable UUID id) {
		return StockItemResponse.from(service.get(id));
	}

	@PutMapping("/{id}")
	StockItemResponse update(@PathVariable UUID id, @Valid @RequestBody UpdateStockItemRequest request) {
		return StockItemResponse.from(service.updateMinimum(id, request.minimum()));
	}

	@DeleteMapping("/{id}")
	ResponseEntity<Void> delete(@PathVariable UUID id) {
		service.delete(id);
		return ResponseEntity.noContent().build();
	}

	@PostMapping("/{id}/movements")
	ResponseEntity<RegisteredMovementResponse> register(@PathVariable UUID id,
			@Valid @RequestBody MovementRequest request) {
		MovementType type = request.manualType();
		StockService.MovementResult result = service.register(id, type, request.quantity(), request.reason());
		URI location = ServletUriComponentsBuilder.fromCurrentRequest().build().toUri();
		return ResponseEntity.created(location).body(RegisteredMovementResponse.from(result));
	}

	/** Mais recentes primeiro. */
	@GetMapping("/{id}/movements")
	PageResult<MovementResponse> movements(@PathVariable UUID id,
			@RequestParam(defaultValue = "0") @Min(0) int page,
			@RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
		return service.listMovements(id, page, size).map(MovementResponse::from);
	}

}
