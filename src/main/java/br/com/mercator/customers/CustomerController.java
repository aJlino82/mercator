package br.com.mercator.customers;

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

/** REST nível 2 (ADR-007). Ativar/inativar seguem o catálogo: POST cria a inativação, DELETE a desfaz. */
@RestController
@RequestMapping("/api/v1/customers")
class CustomerController {

	private final CustomerService service;

	CustomerController(CustomerService service) {
		this.service = service;
	}

	@PostMapping
	ResponseEntity<CustomerResponse> create(@Valid @RequestBody CustomerRequest request) {
		Customer customer = service.create(request.toData());
		URI location = ServletUriComponentsBuilder.fromCurrentRequest()
				.path("/{id}").buildAndExpand(customer.id()).toUri();
		return ResponseEntity.created(location).body(CustomerResponse.from(customer));
	}

	@GetMapping("/{id}")
	CustomerResponse get(@PathVariable UUID id) {
		return CustomerResponse.from(service.get(id));
	}

	/** Ordenação fixa por nome no MVP. phone ignora formatação; q é trecho do nome sem diferenciar caixa. */
	@GetMapping
	PageResult<CustomerResponse> list(
			@RequestParam(required = false) String phone,
			@RequestParam(required = false) String q,
			@RequestParam(required = false) Boolean active,
			@RequestParam(defaultValue = "0") @Min(0) int page,
			@RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
		return service.list(phone, q, active, page, size).map(CustomerResponse::from);
	}

	@PutMapping("/{id}")
	CustomerResponse update(@PathVariable UUID id, @Valid @RequestBody CustomerRequest request) {
		return CustomerResponse.from(service.update(id, request.toData()));
	}

	@DeleteMapping("/{id}")
	ResponseEntity<Void> delete(@PathVariable UUID id) {
		service.delete(id);
		return ResponseEntity.noContent().build();
	}

	@PostMapping("/{id}/deactivation")
	CustomerResponse deactivate(@PathVariable UUID id) {
		return CustomerResponse.from(service.deactivate(id));
	}

	@DeleteMapping("/{id}/deactivation")
	ResponseEntity<Void> activate(@PathVariable UUID id) {
		service.activate(id);
		return ResponseEntity.noContent().build();
	}

}
