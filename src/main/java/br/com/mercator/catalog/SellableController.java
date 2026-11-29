package br.com.mercator.catalog;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import br.com.mercator.shared.NotFoundException;

/** Consulta de itens vendáveis (ADR-010). Hoje só por código de barras; 404 se não houver variação ativa. */
@RestController
@RequestMapping("/api/v1/sellables")
class SellableController {

	private final CatalogQueries queries;

	SellableController(CatalogQueries queries) {
		this.queries = queries;
	}

	@GetMapping
	SellableResponse byBarcode(@RequestParam String barcode) {
		return queries.findSellableByBarcode(barcode)
				.map(SellableResponse::from)
				.orElseThrow(() -> new NotFoundException("Item vendável com código de barras", barcode));
	}

}
