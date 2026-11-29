package br.com.mercator.customers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;

import org.junit.jupiter.api.Test;

import br.com.mercator.shared.NotFoundException;

class CustomerTests {

	private static CustomerData data(String name, String phone, String email, String document) {
		return new CustomerData(name, phone, email, document, "  ");
	}

	private static AddressData address(String street) {
		return new AddressData(" Casa ", street, "10", null, "Centro", "São Paulo", "sp", "01.310-100", null);
	}

	private Customer customerWithAddresses(int count) {
		Customer customer = Customer.create(data("Ana", null, null, null));
		for (int i = 0; i < count; i++) {
			customer.addAddress(address("Rua " + i));
		}
		return customer;
	}

	@Test
	void createNormalizesAndStartsActive() {
		Customer c = Customer.create(data("  Ana Souza ", "(11) 99999-0000", "  Ana@Email.COM ", "529.982.247-25"));

		assertEquals("Ana Souza", c.name());
		assertEquals("11999990000", c.phone());
		assertEquals("ana@email.com", c.email());
		assertEquals("52998224725", c.document());
		assertNull(c.notes());
		assertTrue(c.isActive());
		assertTrue(c.addresses().isEmpty());
	}

	@Test
	void optionalFieldsMayBeBlank() {
		Customer c = Customer.create(data("Ana", " ", "", null));

		assertNull(c.phone());
		assertNull(c.email());
		assertNull(c.document());
	}

	@Test
	void nameIsRequired() {
		assertThrows(IllegalArgumentException.class, () -> Customer.create(data(" ", null, null, null)));
	}

	@Test
	void invalidPhoneAndEmailAreRejected() {
		assertThrows(IllegalArgumentException.class, () -> Customer.create(data("Ana", "12345", null, null)));
		assertThrows(IllegalArgumentException.class, () -> Customer.create(data("Ana", null, "sem-arroba", null)));
		assertThrows(IllegalArgumentException.class, () -> Customer.create(data("Ana", null, "a@b", null)));
	}

	@Test
	void cpfCheckDigitsAreValidated() {
		assertTrue(CustomerFields.isValidCpf("52998224725"));
		assertTrue(CustomerFields.isValidCpf("11144477735"));
		assertFalse(CustomerFields.isValidCpf("52998224726"));
		assertFalse(CustomerFields.isValidCpf("11111111111"));
		assertFalse(CustomerFields.isValidCpf("123"));
		assertThrows(IllegalArgumentException.class, () -> Customer.create(data("Ana", null, null, "529.982.247-26")));
	}

	@Test
	void updateReplacesDataButKeepsActiveAndAddresses() {
		Customer c = customerWithAddresses(1);
		c.deactivate();

		c.update(data("Ana Maria", "11 3333-4444", null, null));

		assertEquals("Ana Maria", c.name());
		assertEquals("1133334444", c.phone());
		assertFalse(c.isActive());
		assertEquals(1, c.addresses().size());
		c.activate();
		assertTrue(c.isActive());
	}

	@Test
	void addressIsNormalizedAndFirstOneBecomesPrimary() {
		Customer c = Customer.create(data("Ana", null, null, null));

		CustomerAddress first = c.addAddress(address("Rua A"));
		CustomerAddress second = c.addAddress(address("Rua B"));

		assertEquals("SP", first.state());
		assertEquals("01310100", first.zipCode());
		assertEquals("Casa", first.label());
		assertTrue(first.isPrimary());
		assertFalse(second.isPrimary());
	}

	@Test
	void addressRequiredFieldsAndFormatsAreValidated() {
		Customer c = Customer.create(data("Ana", null, null, null));

		assertThrows(IllegalArgumentException.class, () -> c.addAddress(address(" ")));
		assertThrows(IllegalArgumentException.class, () -> c.addAddress(
				new AddressData(null, "Rua", "1", null, "Centro", "SP", "SP", "123", null)));
		assertThrows(IllegalArgumentException.class, () -> c.addAddress(
				new AddressData(null, "Rua", "1", null, "Centro", "SP", "S1", "01310100", null)));
		assertTrue(c.addresses().isEmpty());
	}

	@Test
	void markingPrimaryKeepsAtMostOnePrimary() {
		Customer c = customerWithAddresses(3);
		UUID third = c.addresses().get(2).id();

		c.markPrimaryAddress(third);
		c.markPrimaryAddress(third);

		assertEquals(1, c.addresses().stream().filter(CustomerAddress::isPrimary).count());
		assertEquals(third, c.primaryAddress().orElseThrow().id());
		assertThrows(NotFoundException.class, () -> c.markPrimaryAddress(UUID.randomUUID()));
	}

	@Test
	void removingPrimaryPromotesOldestRemaining() {
		Customer c = customerWithAddresses(3);
		UUID first = c.addresses().get(0).id();
		UUID second = c.addresses().get(1).id();

		c.removeAddress(first);

		assertEquals(2, c.addresses().size());
		assertEquals(second, c.primaryAddress().orElseThrow().id());
		assertEquals(1, c.addresses().stream().filter(CustomerAddress::isPrimary).count());
	}

	@Test
	void removingLastAddressLeavesNoPrimary() {
		Customer c = customerWithAddresses(1);

		c.removeAddress(c.addresses().get(0).id());

		assertTrue(c.primaryAddress().isEmpty());
		assertThrows(NotFoundException.class, () -> c.removeAddress(UUID.randomUUID()));
	}

	@Test
	void updateAddressKeepsPrimaryFlag() {
		Customer c = customerWithAddresses(2);
		UUID first = c.addresses().get(0).id();

		CustomerAddress updated = c.updateAddress(first, address("Rua Nova"));

		assertEquals("Rua Nova", updated.street());
		assertTrue(updated.isPrimary());
	}

}
