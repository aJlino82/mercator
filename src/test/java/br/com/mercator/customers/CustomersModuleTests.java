package br.com.mercator.customers;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.modulith.test.ApplicationModuleTest;

import br.com.mercator.support.EnabledIfDatabaseConfigured;

/** Sobe só o módulo customers (com banco): garante que ele fecha o contexto sem depender de outros módulos. */
@ApplicationModuleTest
@EnabledIfDatabaseConfigured
class CustomersModuleTests {

	@Autowired
	CustomerQueries queries;

	@Test
	void exposesPublicApiAndFindsNothingForUnknownIds() {
		assertTrue(queries.findById(UUID.randomUUID()).isEmpty());
		assertTrue(queries.findById(null).isEmpty());
	}

}
