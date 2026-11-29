package br.com.mercator.inventory;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

import java.math.BigDecimal;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.modulith.test.ApplicationModuleTest;
import org.springframework.modulith.test.ApplicationModuleTest.BootstrapMode;

import br.com.mercator.support.EnabledIfDatabaseConfigured;

/** Sobe o módulo inventory com o catalog (sua dependência direta) e banco; ignora variação sem estoque. */
@ApplicationModuleTest(mode = BootstrapMode.DIRECT_DEPENDENCIES)
@EnabledIfDatabaseConfigured
class InventoryModuleTests {

	@Autowired
	InventoryCommands commands;

	@Test
	void saleOfVariantWithoutStockItemIsIgnored() {
		assertDoesNotThrow(() -> commands.registerSale(UUID.randomUUID(), BigDecimal.ONE, "pedido"));
	}

}
