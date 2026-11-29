package br.com.mercator.catalog;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.modulith.test.ApplicationModuleTest;

import br.com.mercator.support.EnabledIfDatabaseConfigured;

/** Sobe só o módulo catalog (com banco): garante que ele fecha o contexto sem depender de outros módulos. */
@ApplicationModuleTest
@EnabledIfDatabaseConfigured
class CatalogModuleTests {

	@Autowired
	CatalogQueries queries;

	@Test
	void exposesPublicApiAndFindsNothingForUnknownIds() {
		assertTrue(queries.findSellable(UUID.randomUUID(), UUID.randomUUID()).isEmpty());
		assertTrue(queries.findSellableByBarcode("0000000000000").isEmpty());
	}

}
