package br.com.mercator.customers;

import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.mercator.shared.NotFoundException;

/** Casos de uso de endereço. Tudo passa pelo aggregate Customer, que garante o principal único. */
@Service
class CustomerAddressService {

	private final CustomerRepository customers;

	CustomerAddressService(CustomerRepository customers) {
		this.customers = customers;
	}

	@Transactional
	public CustomerAddress add(UUID customerId, AddressData data) {
		Customer customer = customer(customerId);
		CustomerAddress address = customer.addAddress(data);
		customers.save(customer);
		return customer.address(address.id());
	}

	@Transactional
	public CustomerAddress update(UUID customerId, UUID addressId, AddressData data) {
		Customer customer = customer(customerId);
		CustomerAddress address = customer.updateAddress(addressId, data);
		customers.save(customer);
		return address;
	}

	/** Idempotente: marcar o endereço que já é o principal não muda nada. */
	@Transactional
	public CustomerAddress markPrimary(UUID customerId, UUID addressId) {
		Customer customer = customer(customerId);
		CustomerAddress address = customer.markPrimaryAddress(addressId);
		customers.save(customer);
		return address;
	}

	/** Soft delete (ADR-011). Se era o principal, o mais antigo restante assume. */
	@Transactional
	public void delete(UUID customerId, UUID addressId) {
		Customer customer = customer(customerId);
		customer.removeAddress(addressId);
		customers.save(customer);
	}

	@Transactional(readOnly = true)
	public CustomerAddress get(UUID customerId, UUID addressId) {
		return customer(customerId).address(addressId);
	}

	@Transactional(readOnly = true)
	public List<CustomerAddress> list(UUID customerId) {
		return customer(customerId).addresses();
	}

	private Customer customer(UUID id) {
		return customers.findById(id).orElseThrow(() -> new NotFoundException("Cliente", id));
	}

}
