package br.com.mercator.catalog;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import br.com.mercator.shared.Money;
import br.com.mercator.support.EnabledIfDatabaseConfigured;

/** Fluxo completo contra o Postgres local. Só roda com .env ou DB_HOST/DB_URL; faz rollback ao final. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@EnabledIfDatabaseConfigured
class CatalogFlowTests {

	@Autowired
	MockMvc mvc;

	@Autowired
	CatalogQueries catalogQueries;

	private String category(String unique) throws Exception {
		return idFromLocation(mvc.perform(post("/api/v1/product-categories")
				.contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Cat " + unique + "\"}"))
				.andExpect(status().isCreated()).andReturn());
	}

	private MvcResult createProduct(String categoryId, String name, String extraJson) throws Exception {
		return mvc.perform(post("/api/v1/products").contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"name":"%s","categoryId":"%s","saleUnit":"UNIT"%s}
						""".formatted(name, categoryId, extraJson))).andReturn();
	}

	@Test
	void simpleProductGetsStandardVariantAndIsSoldByIt() throws Exception {
		String unique = UUID.randomUUID().toString();
		String categoryId = category(unique);

		MvcResult prod = mvc.perform(post("/api/v1/products").contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"name":"Prod %s","categoryId":"%s","price":12.5,"sku":"%s","saleUnit":"UNIT","requiresPreparation":true}
						""".formatted(unique, categoryId, unique)))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.variants.length()").value(1))
				.andExpect(jsonPath("$.variants[0].name").value("Padrão"))
				.andExpect(jsonPath("$.variants[0].sku").value(unique))
				.andExpect(jsonPath("$.variants[0].price.amount").value("12.50"))
				.andReturn();
		UUID productId = UUID.fromString(idFromLocation(prod));
		UUID variantId = UUID.fromString(variantIdOf(productId));

		ProductSnapshot sellable = catalogQueries.findSellable(productId, variantId).orElseThrow();
		assertEquals(Money.of("12.50"), sellable.price());
		assertEquals(unique, sellable.sku());

		mvc.perform(post("/api/v1/products/{id}/deactivation", productId)).andExpect(status().isOk());
		assertTrue(catalogQueries.findSellable(productId, variantId).isEmpty());

		mvc.perform(post("/api/v1/products").contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"name":"Outro","sku":"%s","categoryId":"%s","price":1,"saleUnit":"UNIT"}
						""".formatted(unique, categoryId)))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("SKU_TAKEN"));
	}

	@Test
	void blankSkuIsGeneratedAndSellableRequiresVariant() throws Exception {
		String unique = UUID.randomUUID().toString();
		MvcResult prod = createProduct(category(unique), "Suco " + unique, ",\"price\":8");
		assertEquals(201, prod.getResponse().getStatus());
		UUID productId = UUID.fromString(idFromLocation(prod));

		mvc.perform(get("/api/v1/products/{id}", productId))
				.andExpect(jsonPath("$.variants[0].sku").value(org.hamcrest.Matchers.matchesPattern("SKU-[0-9A-F]{8}")));
		assertTrue(catalogQueries.findSellable(productId, null).isEmpty());
		assertTrue(catalogQueries.findSellable(productId, UUID.randomUUID()).isEmpty());
	}

	@Test
	void duplicateBarcodeReturns409AndLookupByBarcodeWorks() throws Exception {
		String unique = UUID.randomUUID().toString();
		String barcode = "7" + Math.abs(unique.hashCode() % 1_000_000_000);
		String categoryId = category(unique);

		MvcResult prod = createProduct(categoryId, "Coca " + unique, ",\"price\":6,\"barcode\":\"" + barcode + "\"");
		assertEquals(201, prod.getResponse().getStatus());
		UUID productId = UUID.fromString(idFromLocation(prod));

		mvc.perform(get("/api/v1/sellables").param("barcode", barcode))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.productId").value(productId.toString()))
				.andExpect(jsonPath("$.price.amount").value("6.00"));
		assertTrue(catalogQueries.findSellableByBarcode(barcode).isPresent());

		mvc.perform(get("/api/v1/sellables").param("barcode", "nao-existe-" + unique))
				.andExpect(status().isNotFound());

		MvcResult dup = createProduct(categoryId, "Outra " + unique, ",\"price\":1,\"barcode\":\"" + barcode + "\"");
		assertEquals(409, dup.getResponse().getStatus());

		mvc.perform(post("/api/v1/products/{id}/variants", productId).contentType(MediaType.APPLICATION_JSON)
				.content("{\"name\":\"Zero\",\"barcode\":\"%s\",\"price\":6}".formatted(barcode)))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("BARCODE_TAKEN"));

		mvc.perform(post("/api/v1/products/{id}/deactivation", productId)).andExpect(status().isOk());
		assertTrue(catalogQueries.findSellableByBarcode(barcode).isEmpty());
	}

	@Test
	void variantsAndAttributesArePersistedAndLastActiveVariantIsProtected() throws Exception {
		String unique = UUID.randomUUID().toString();
		MvcResult prod = createProduct(category(unique), "Acai " + unique, ",\"price\":5");
		UUID productId = UUID.fromString(idFromLocation(prod));

		UUID variantId = UUID.fromString(idFromLocation(mvc.perform(
				post("/api/v1/products/{id}/variants", productId).contentType(MediaType.APPLICATION_JSON)
						.content("{\"name\":\"500 ml\",\"sku\":\"V-%s\",\"price\":18.9}".formatted(unique)))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.price.amount").value("18.90")).andReturn()));

		mvc.perform(post("/api/v1/products/{id}/variants", productId).contentType(MediaType.APPLICATION_JSON)
				.content("{\"name\":\"500 ML\",\"price\":1}"))
				.andExpect(status().isConflict());
		mvc.perform(post("/api/v1/products/{id}/variants", productId).contentType(MediaType.APPLICATION_JSON)
				.content("{\"name\":\"1 L\",\"sku\":\"V-%s\",\"price\":1}".formatted(unique)))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("SKU_TAKEN"));

		mvc.perform(put("/api/v1/products/{id}/attributes", productId).contentType(MediaType.APPLICATION_JSON)
				.content("{\"cor\":\"roxo\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.attributes.cor").value("roxo"));

		ProductSnapshot bySize = catalogQueries.findSellable(productId, variantId).orElseThrow();
		assertEquals(Money.of("18.90"), bySize.price());
		assertEquals(variantId, bySize.variantId());

		UUID standardId = UUID.fromString(variantIdOf(productId, "Padrão"));
		mvc.perform(post("/api/v1/products/{id}/variants/{v}/deactivation", productId, standardId))
				.andExpect(status().isOk());
		// 500 ml é a única ativa: não pode desativar a última ativa.
		mvc.perform(post("/api/v1/products/{id}/variants/{v}/deactivation", productId, variantId))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("LAST_ACTIVE_VARIANT"));
		assertTrue(catalogQueries.findSellable(productId, variantId).isPresent());
	}

	@Test
	void softDeleteHidesRecordsFreesSkuAndEnforcesRules() throws Exception {
		String unique = UUID.randomUUID().toString();
		String categoryId = category(unique);
		String sku = "D-" + unique;
		String barcode = "8" + Math.abs(unique.hashCode() % 1_000_000_000);
		UUID productId = UUID.fromString(idFromLocation(createProduct(categoryId, "Del " + unique,
				",\"price\":3,\"sku\":\"" + sku + "\",\"barcode\":\"" + barcode + "\"")));
		UUID standardId = UUID.fromString(variantIdOf(productId));
		UUID extraId = UUID.fromString(idFromLocation(mvc.perform(
				post("/api/v1/products/{id}/variants", productId).contentType(MediaType.APPLICATION_JSON)
						.content("{\"name\":\"Extra\",\"price\":4}"))
				.andExpect(status().isCreated()).andReturn()));

		mvc.perform(delete("/api/v1/product-categories/{id}", categoryId))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("CATEGORY_HAS_PRODUCTS"));

		// exclui variação: 204, some (404), SKU livre para reuso; a última viva não pode ser excluída
		mvc.perform(delete("/api/v1/products/{id}/variants/{v}", productId, standardId))
				.andExpect(status().isNoContent());
		mvc.perform(get("/api/v1/products/{id}/variants/{v}", productId, standardId))
				.andExpect(status().isNotFound());
		mvc.perform(get("/api/v1/sellables").param("barcode", barcode)).andExpect(status().isNotFound());
		assertTrue(catalogQueries.findSellable(productId, standardId).isEmpty());
		assertTrue(catalogQueries.findSellableByBarcode(barcode).isEmpty());
		mvc.perform(post("/api/v1/products/{id}/variants", productId).contentType(MediaType.APPLICATION_JSON)
				.content("{\"name\":\"Padrão\",\"sku\":\"%s\",\"barcode\":\"%s\",\"price\":5}".formatted(sku, barcode)))
				.andExpect(status().isCreated());
		mvc.perform(delete("/api/v1/products/{id}/variants/{v}", productId, extraId))
				.andExpect(status().isNoContent());
		UUID reusedId = UUID.fromString(variantIdOf(productId, "Padrão"));
		mvc.perform(delete("/api/v1/products/{id}/variants/{v}", productId, reusedId))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("LAST_VARIANT"));

		// exclui produto: 204, some (404) junto com as variações; depois a categoria pode ser excluída
		mvc.perform(delete("/api/v1/products/{id}", productId)).andExpect(status().isNoContent());
		mvc.perform(get("/api/v1/products/{id}", productId)).andExpect(status().isNotFound());
		assertTrue(catalogQueries.findSellable(productId, reusedId).isEmpty());
		assertTrue(catalogQueries.findSellableByBarcode(barcode).isEmpty());
		mvc.perform(delete("/api/v1/products/{id}", productId)).andExpect(status().isNotFound());

		mvc.perform(delete("/api/v1/product-categories/{id}", categoryId)).andExpect(status().isNoContent());
		mvc.perform(get("/api/v1/product-categories/{id}", categoryId)).andExpect(status().isNotFound());
		// nome da categoria excluída pode ser reutilizado
		category(unique);
	}

	private String variantIdOf(UUID productId, String name) throws Exception {
		String json = mvc.perform(get("/api/v1/products/{id}", productId)).andReturn().getResponse()
				.getContentAsString();
		java.util.List<String> ids = com.jayway.jsonpath.JsonPath.read(json, "$.variants[?(@.name=='" + name + "')].id");
		return ids.get(0);
	}

	private String variantIdOf(UUID productId) throws Exception {
		String json = mvc.perform(get("/api/v1/products/{id}", productId)).andReturn().getResponse()
				.getContentAsString();
		return com.jayway.jsonpath.JsonPath.read(json, "$.variants[0].id");
	}

	private static String idFromLocation(MvcResult result) {
		String location = result.getResponse().getHeader("Location");
		return location.substring(location.lastIndexOf('/') + 1);
	}

}
