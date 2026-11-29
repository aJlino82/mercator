package br.com.mercator.catalog;

import java.net.URI;
import java.util.Map;
import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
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

/** REST nível 2 (ADR-007). Ativar/inativar são sub-recursos: POST cria a inativação, DELETE a desfaz. */
@RestController
@RequestMapping("/api/v1/products")
class ProductController {

	private final ProductService service;

	ProductController(ProductService service) {
		this.service = service;
	}

	@PostMapping
	ResponseEntity<ProductResponse> create(@Validated(ProductRequest.OnCreate.class) @RequestBody ProductRequest request) {
		Product product = service.create(request.toData());
		URI location = ServletUriComponentsBuilder.fromCurrentRequest()
				.path("/{id}").buildAndExpand(product.id()).toUri();
		return ResponseEntity.created(location).body(ProductResponse.from(product));
	}

	@GetMapping("/{id}")
	ProductResponse get(@PathVariable UUID id) {
		return ProductResponse.from(service.get(id));
	}

	/** Ordenação fixa por nome no MVP (o parâmetro sort da ADR-007 fica para depois). */
	@GetMapping
	PageResult<ProductResponse> list(
			@RequestParam(required = false) Boolean active,
			@RequestParam(defaultValue = "0") @Min(0) int page,
			@RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
		return service.list(active, page, size).map(ProductResponse::from);
	}

	@PutMapping("/{id}")
	ProductResponse update(@PathVariable UUID id, @Valid @RequestBody ProductRequest request) {
		return ProductResponse.from(service.update(id, request.toData()));
	}

	/** Atributos descritivos (chave/valor): PUT substitui o conjunto inteiro; corpo é o próprio mapa. */
	@PutMapping("/{id}/attributes")
	ProductResponse replaceAttributes(@PathVariable UUID id, @RequestBody Map<String, String> attributes) {
		return ProductResponse.from(service.replaceAttributes(id, attributes));
	}

	@DeleteMapping("/{id}")
	ResponseEntity<Void> delete(@PathVariable UUID id) {
		service.delete(id);
		return ResponseEntity.noContent().build();
	}

	@PostMapping("/{id}/deactivation")
	ProductResponse deactivate(@PathVariable UUID id) {
		return ProductResponse.from(service.deactivate(id));
	}

	@DeleteMapping("/{id}/deactivation")
	ResponseEntity<Void> activate(@PathVariable UUID id) {
		service.activate(id);
		return ResponseEntity.noContent().build();
	}

}
