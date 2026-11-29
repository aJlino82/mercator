package br.com.mercator.customers;

import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Implementa o contrato público do módulo (usado por sales no futuro). */
@Service
class CustomerQueriesService implements CustomerQueries {

	private final CustomerRepository customers;

	CustomerQueriesService(CustomerRepository customers) {
		this.customers = customers;
	}

	@Override
	@Transactional(readOnly = true)
	public Optional<CustomerSnapshot> findById(UUID id) {
		if (id == null) {
			return Optional.empty();
		}
		return customers.findById(id).map(CustomerQueriesService::snapshot);
	}

	private static CustomerSnapshot snapshot(Customer c) {
		AddressSnapshot primary = c.primaryAddress()
				.map(a -> new AddressSnapshot(a.id(), a.label(), a.street(), a.number(), a.complement(),
						a.district(), a.city(), a.state(), a.zipCode(), a.reference()))
				.orElse(null);
		return new CustomerSnapshot(c.id(), c.name(), c.phone(), c.email(), c.document(), c.isActive(), primary);
	}

}
