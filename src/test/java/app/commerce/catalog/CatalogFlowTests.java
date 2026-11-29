package app.commerce.catalog;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import app.commerce.shared.Money;

/** Fluxo completo contra o Postgres local. Só roda com DB_URL definida; faz rollback ao final. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@EnabledIfEnvironmentVariable(named = "DB_URL", matches = ".+")
class CatalogFlowTests {

	@Autowired
	MockMvc mvc;

	@Autowired
	CatalogQueries catalogQueries;

	@Test
	void createsCategoryAndProductThenDeactivates() throws Exception {
		String unique = UUID.randomUUID().toString();

		MvcResult cat = mvc.perform(post("/api/v1/product-categories").contentType(MediaType.APPLICATION_JSON)
				.content("{\"name\":\"Cat " + unique + "\"}"))
				.andExpect(status().isCreated()).andReturn();
		String categoryId = idFromLocation(cat);

		MvcResult prod = mvc.perform(post("/api/v1/products").contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"name":"Prod %s","sku":"%s","categoryId":"%s","price":12.5,"saleUnit":"UNIT","requiresPreparation":true}
						""".formatted(unique, unique, categoryId)))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.price.amount").value("12.50"))
				.andReturn();
		UUID productId = UUID.fromString(idFromLocation(prod));

		mvc.perform(get("/api/v1/products/{id}", productId)).andExpect(status().isOk());

		Optional<ProductSnapshot> sellable = catalogQueries.findSellable(productId);
		assertTrue(sellable.isPresent());
		assertEquals(Money.of("12.50"), sellable.get().price());

		mvc.perform(post("/api/v1/products/{id}/deactivation", productId)).andExpect(status().isOk());
		assertTrue(catalogQueries.findSellable(productId).isEmpty());

		mvc.perform(post("/api/v1/products").contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"name":"Outro","sku":"%s","categoryId":"%s","price":1,"saleUnit":"UNIT"}
						""".formatted(unique, categoryId)))
				.andExpect(status().isConflict());
	}

	private static String idFromLocation(MvcResult result) {
		String location = result.getResponse().getHeader("Location");
		return location.substring(location.lastIndexOf('/') + 1);
	}

}
