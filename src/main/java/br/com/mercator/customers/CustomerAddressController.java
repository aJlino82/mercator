package br.com.mercator.customers;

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

/**
 * Endereços como sub-recurso do cliente (ADR-007). O principal é o sub-recurso singular
 * {@code /addresses/{addressId}/primary}: PUT é idempotente (marcar de novo não muda nada) e
 * troca o principal anterior no mesmo agregado; não há DELETE (sempre há um principal se há endereços).
 */
@RestController
@RequestMapping("/api/v1/customers/{customerId}/addresses")
class CustomerAddressController {

	private final CustomerAddressService service;

	CustomerAddressController(CustomerAddressService service) {
		this.service = service;
	}

	@PostMapping
	ResponseEntity<AddressResponse> create(@PathVariable UUID customerId, @Valid @RequestBody AddressRequest request) {
		CustomerAddress address = service.add(customerId, request.toData());
		URI location = ServletUriComponentsBuilder.fromCurrentRequest()
				.path("/{id}").buildAndExpand(address.id()).toUri();
		return ResponseEntity.created(location).body(AddressResponse.from(address));
	}

	@GetMapping
	List<AddressResponse> list(@PathVariable UUID customerId) {
		return service.list(customerId).stream().map(AddressResponse::from).toList();
	}

	@GetMapping("/{addressId}")
	AddressResponse get(@PathVariable UUID customerId, @PathVariable UUID addressId) {
		return AddressResponse.from(service.get(customerId, addressId));
	}

	@PutMapping("/{addressId}")
	AddressResponse update(@PathVariable UUID customerId, @PathVariable UUID addressId,
			@Valid @RequestBody AddressRequest request) {
		return AddressResponse.from(service.update(customerId, addressId, request.toData()));
	}

	@DeleteMapping("/{addressId}")
	ResponseEntity<Void> delete(@PathVariable UUID customerId, @PathVariable UUID addressId) {
		service.delete(customerId, addressId);
		return ResponseEntity.noContent().build();
	}

	@PutMapping("/{addressId}/primary")
	AddressResponse markPrimary(@PathVariable UUID customerId, @PathVariable UUID addressId) {
		return AddressResponse.from(service.markPrimary(customerId, addressId));
	}

}
