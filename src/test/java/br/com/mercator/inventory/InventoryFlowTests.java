package br.com.mercator.inventory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.event.EventListener;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import br.com.mercator.inventory.events.StockBelowMinimum;
import br.com.mercator.support.EnabledIfDatabaseConfigured;
import jakarta.persistence.EntityManager;
import java.util.ArrayList;
import java.util.List;

/** Fluxo completo contra o Postgres local. Só roda com .env ou DB_HOST/DB_URL; faz rollback ao final. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@EnabledIfDatabaseConfigured
@Import(InventoryFlowTests.EventCollector.class)
class InventoryFlowTests {

	/** Coleta os eventos publicados para conferir a publicação no save. */
	@TestConfiguration
	static class EventCollector {
		final List<StockBelowMinimum> events = new ArrayList<>();

		@EventListener
		void on(StockBelowMinimum event) {
			events.add(event);
		}
	}

	@Autowired
	MockMvc mvc;

	@Autowired
	InventoryCommands commands;

	@Autowired
	EntityManager em;

	@Autowired
	EventCollector collector;

	@Autowired
	StockItemRepository items;

	private UUID variant() throws Exception {
		String unique = UUID.randomUUID().toString();
		String categoryId = idFromLocation(mvc.perform(post("/api/v1/product-categories")
				.contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Cat " + unique + "\"}"))
				.andExpect(status().isCreated()).andReturn());
		MvcResult prod = mvc.perform(post("/api/v1/products").contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"name":"Lata %s","categoryId":"%s","price":6,"sku":"%s","saleUnit":"UNIT"}
						""".formatted(unique, categoryId, unique)))
				.andExpect(status().isCreated()).andReturn();
		String json = mvc.perform(get("/api/v1/products/{id}", idFromLocation(prod))).andReturn().getResponse()
				.getContentAsString();
		return UUID.fromString(com.jayway.jsonpath.JsonPath.read(json, "$.variants[0].id"));
	}

	private MvcResult createItem(String json) throws Exception {
		return mvc.perform(post("/api/v1/stock-items").contentType(MediaType.APPLICATION_JSON).content(json))
				.andReturn();
	}

	private void movement(UUID id, String type, String quantity) throws Exception {
		mvc.perform(post("/api/v1/stock-items/{id}/movements", id).contentType(MediaType.APPLICATION_JSON)
				.content("{\"type\":\"%s\",\"quantity\":%s}".formatted(type, quantity)))
				.andExpect(status().isCreated());
	}

	@Test
	void fullLifecycleWithLedgerAndUniquenessFreedByDelete() throws Exception {
		UUID variantId = variant();

		MvcResult created = createItem(
				"{\"variantId\":\"%s\",\"initialQuantity\":10,\"minimum\":4}".formatted(variantId));
		assertEquals(201, created.getResponse().getStatus());
		UUID id = UUID.fromString(idFromLocation(created));

		mvc.perform(get("/api/v1/stock-items/{id}", id))
				.andExpect(jsonPath("$.quantity").value(10.0))
				.andExpect(jsonPath("$.belowMinimum").value(false))
				.andExpect(jsonPath("$.negative").value(false));

		// segunda tentativa na mesma variação: 409; variação inexistente: 404
		MvcResult dup = createItem("{\"variantId\":\"%s\"}".formatted(variantId));
		assertEquals(409, dup.getResponse().getStatus());
		assertEquals("STOCK_ITEM_EXISTS", com.jayway.jsonpath.JsonPath.read(dup.getResponse().getContentAsString(), "$.code"));
		assertEquals(404, createItem("{\"variantId\":\"%s\"}".formatted(UUID.randomUUID())).getResponse().getStatus());

		// perda cruza o mínimo; ajuste pela contagem física; venda deixa negativo
		movement(id, "LOSS", "7");
		assertEquals(1, collector.events.size());
		mvc.perform(get("/api/v1/stock-items/{id}", id))
				.andExpect(jsonPath("$.quantity").value(3.0))
				.andExpect(jsonPath("$.belowMinimum").value(true));
		mvc.perform(post("/api/v1/stock-items/{id}/movements", id).contentType(MediaType.APPLICATION_JSON)
				.content("{\"type\":\"ADJUSTMENT\",\"quantity\":5,\"reason\":\"contagem\"}"))
				.andExpect(jsonPath("$.movement.quantity").value(2.0))
				.andExpect(jsonPath("$.movement.resultingQuantity").value(5.0));
		commands.registerSale(variantId, new BigDecimal("8"), "pedido 1");
		mvc.perform(get("/api/v1/stock-items/{id}", id))
				.andExpect(jsonPath("$.quantity").value(-3.0))
				.andExpect(jsonPath("$.negative").value(true));

		// SALE não vem pela API
		mvc.perform(post("/api/v1/stock-items/{id}/movements", id).contentType(MediaType.APPLICATION_JSON)
				.content("{\"type\":\"SALE\",\"quantity\":1}"))
				.andExpect(status().isBadRequest());

		// razão: ENTRY inicial, LOSS, ADJUSTMENT, SALE (mais recentes primeiro)
		mvc.perform(get("/api/v1/stock-items/{id}/movements", id))
				.andExpect(jsonPath("$.page.totalElements").value(4))
				.andExpect(jsonPath("$.content[0].type").value("SALE"))
				.andExpect(jsonPath("$.content[0].quantity").value(-8.0))
				.andExpect(jsonPath("$.content[3].type").value("ENTRY"))
				.andExpect(jsonPath("$.content[3].reason").value("Saldo inicial"));
		mvc.perform(get("/api/v1/stock-items/{id}/movements", id).param("size", "2").param("page", "1"))
				.andExpect(jsonPath("$.content.length()").value(2))
				.andExpect(jsonPath("$.page.totalPages").value(2));

		// mínimo
		mvc.perform(put("/api/v1/stock-items/{id}", id).contentType(MediaType.APPLICATION_JSON)
				.content("{\"minimum\":1.5}"))
				.andExpect(status().isOk()).andExpect(jsonPath("$.minimum").value(1.5));

		// exclusão libera a variação; o razão do item excluído some da API
		mvc.perform(delete("/api/v1/stock-items/{id}", id)).andExpect(status().isNoContent());
		mvc.perform(get("/api/v1/stock-items/{id}", id)).andExpect(status().isNotFound());
		mvc.perform(get("/api/v1/stock-items/{id}/movements", id)).andExpect(status().isNotFound());
		mvc.perform(delete("/api/v1/stock-items/{id}", id)).andExpect(status().isNotFound());
		commands.registerSale(variantId, BigDecimal.ONE, "ignorada");
		assertEquals(201, createItem("{\"variantId\":\"%s\"}".formatted(variantId)).getResponse().getStatus());
	}

	@Test
	void listFiltersByVariantAndBelowMinimum() throws Exception {
		UUID low = variant();
		UUID ok = variant();
		UUID lowId = UUID.fromString(idFromLocation(
				createItem("{\"variantId\":\"%s\",\"initialQuantity\":1,\"minimum\":5}".formatted(low))));
		createItem("{\"variantId\":\"%s\",\"initialQuantity\":9,\"minimum\":5}".formatted(ok));

		mvc.perform(get("/api/v1/stock-items").param("variantId", low.toString()))
				.andExpect(jsonPath("$.page.totalElements").value(1))
				.andExpect(jsonPath("$.content[0].id").value(lowId.toString()));
		mvc.perform(get("/api/v1/stock-items").param("variantId", ok.toString()).param("belowMinimum", "true"))
				.andExpect(jsonPath("$.page.totalElements").value(0));
		mvc.perform(get("/api/v1/stock-items").param("variantId", ok.toString()).param("belowMinimum", "false"))
				.andExpect(jsonPath("$.page.totalElements").value(1));
		mvc.perform(get("/api/v1/stock-items").param("variantId", low.toString()).param("belowMinimum", "true"))
				.andExpect(jsonPath("$.content[0].belowMinimum").value(true));
	}

	@Test
	void initialQuantityZeroCreatesNoMovementAndInvalidIsRejected() throws Exception {
		UUID id = UUID.fromString(idFromLocation(createItem("{\"variantId\":\"%s\"}".formatted(variant()))));
		mvc.perform(get("/api/v1/stock-items/{id}/movements", id))
				.andExpect(jsonPath("$.page.totalElements").value(0));

		assertEquals(400, createItem("{\"variantId\":\"%s\",\"initialQuantity\":-1}".formatted(variant()))
				.getResponse().getStatus());
	}

	@Test
	void versionIsCheckedOnUpdate() throws Exception {
		UUID id = UUID.fromString(idFromLocation(createItem("{\"variantId\":\"%s\"}".formatted(variant()))));
		em.flush();

		// outra "sessão" alterou a linha: o UPDATE com a versão antiga não acha nada
		em.createNativeQuery("update stock_item set version = version + 1 where id = :id")
				.setParameter("id", id).executeUpdate();
		items.findById(id).orElseThrow().changeMinimum(BigDecimal.TEN);

		assertThrows(jakarta.persistence.OptimisticLockException.class, () -> em.flush());
	}

	private static String idFromLocation(MvcResult result) {
		String location = result.getResponse().getHeader("Location");
		return location.substring(location.lastIndexOf('/') + 1);
	}

}
