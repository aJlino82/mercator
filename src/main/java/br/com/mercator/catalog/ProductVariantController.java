package br.com.mercator.catalog;

import java.net.URI;
import java.util.List;
import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import jakarta.validation.Valid;

/** Variações como sub-recurso do produto (ADR-007). Ativar/inativar segue o mesmo padrão do produto. */
@RestController
@RequestMapping("/api/v1/products/{productId}/variants")
class ProductVariantController {

	private final ProductVariantService service;

	ProductVariantController(ProductVariantService service) {
		this.service = service;
	}

	@PostMapping
	ResponseEntity<VariantResponse> create(@PathVariable UUID productId, @Valid @RequestBody VariantRequest request) {
		ProductVariant variant = service.add(productId, request.toData());
		URI location = ServletUriComponentsBuilder.fromCurrentRequest()
				.path("/{id}").buildAndExpand(variant.id()).toUri();
		return ResponseEntity.created(location).body(VariantResponse.from(variant));
	}

	@GetMapping
	List<VariantResponse> list(@PathVariable UUID productId) {
		return service.list(productId).stream().map(VariantResponse::from).toList();
	}

	@GetMapping("/{variantId}")
	VariantResponse get(@PathVariable UUID productId, @PathVariable UUID variantId) {
		return VariantResponse.from(service.get(productId, variantId));
	}

	@PutMapping("/{variantId}")
	VariantResponse update(@PathVariable UUID productId, @PathVariable UUID variantId,
			@Valid @RequestBody VariantRequest request) {
		return VariantResponse.from(service.update(productId, variantId, request.toData()));
	}

	@DeleteMapping("/{variantId}")
	ResponseEntity<Void> delete(@PathVariable UUID productId, @PathVariable UUID variantId) {
		service.delete(productId, variantId);
		return ResponseEntity.noContent().build();
	}

	@PostMapping("/{variantId}/deactivation")
	VariantResponse deactivate(@PathVariable UUID productId, @PathVariable UUID variantId) {
		return VariantResponse.from(service.deactivate(productId, variantId));
	}

	@DeleteMapping("/{variantId}/deactivation")
	ResponseEntity<Void> activate(@PathVariable UUID productId, @PathVariable UUID variantId) {
		service.activate(productId, variantId);
		return ResponseEntity.noContent().build();
	}

}
