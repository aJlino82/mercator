package br.com.mercator.customers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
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

import br.com.mercator.support.EnabledIfDatabaseConfigured;

/** Fluxo completo contra o Postgres local. Só roda com .env ou DB_HOST/DB_URL; faz rollback ao final. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@EnabledIfDatabaseConfigured
class CustomersFlowTests {

	@Autowired
	MockMvc mvc;

	@Autowired
	CustomerQueries customerQueries;

	/** Telefone e e-mail únicos por execução (o banco local pode ter dados de outros testes). */
	private static String uniquePhone() {
		return "119" + String.format("%08d", Math.abs(UUID.randomUUID().getMostSignificantBits() % 100_000_000));
	}

	private MvcResult createCustomer(String json) throws Exception {
		return mvc.perform(post("/api/v1/customers").contentType(MediaType.APPLICATION_JSON).content(json))
				.andReturn();
	}

	private String addressJson(String street) {
		return """
				{"label":"Casa","street":"%s","number":"10","district":"Centro","city":"São Paulo","state":"sp","zipCode":"01310-100"}
				""".formatted(street);
	}

	private UUID addAddress(UUID customerId, String street) throws Exception {
		return UUID.fromString(idFromLocation(mvc.perform(post("/api/v1/customers/{c}/addresses", customerId)
				.contentType(MediaType.APPLICATION_JSON).content(addressJson(street)))
				.andExpect(status().isCreated()).andReturn()));
	}

	@Test
	void uniquenessIsCheckedOnNormalizedValuesAndFreedByDelete() throws Exception {
		String unique = UUID.randomUUID().toString();
		String phone = uniquePhone();
		String masked = "(%s) %s-%s".formatted(phone.substring(0, 2), phone.substring(2, 7), phone.substring(7));
		String email = unique + "@email.com";

		MvcResult created = createCustomer("""
				{"name":"Ana %s","phone":"%s","email":"%s","document":"529.982.247-25"}
				""".formatted(unique, masked, email.toUpperCase()));
		assertEquals(201, created.getResponse().getStatus());
		UUID id = UUID.fromString(idFromLocation(created));

		mvc.perform(get("/api/v1/customers/{id}", id))
				.andExpect(jsonPath("$.phone").value(phone))
				.andExpect(jsonPath("$.email").value(email))
				.andExpect(jsonPath("$.document").value("52998224725"));

		// mesmo telefone sem máscara, mesmo e-mail e mesmo CPF: 409 com códigos distintos
		assertCode(createCustomer("{\"name\":\"B\",\"phone\":\"%s\"}".formatted(phone)), 409, "CUSTOMER_PHONE_TAKEN");
		assertCode(createCustomer("{\"name\":\"B\",\"email\":\"%s\"}".formatted(email)), 409, "CUSTOMER_EMAIL_TAKEN");
		assertCode(createCustomer("{\"name\":\"B\",\"document\":\"52998224725\"}"), 409, "CUSTOMER_DOCUMENT_TAKEN");
		assertEquals(400, createCustomer("{\"name\":\"B\",\"document\":\"52998224726\"}").getResponse().getStatus());

		// atualizar o próprio cliente com os mesmos dados não conflita
		mvc.perform(put("/api/v1/customers/{id}", id).contentType(MediaType.APPLICATION_JSON)
				.content("{\"name\":\"Ana Maria\",\"phone\":\"%s\",\"email\":\"%s\",\"document\":\"52998224725\"}"
						.formatted(phone, email)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.name").value("Ana Maria"));

		// exclusão libera telefone, e-mail e CPF
		mvc.perform(delete("/api/v1/customers/{id}", id)).andExpect(status().isNoContent());
		mvc.perform(get("/api/v1/customers/{id}", id)).andExpect(status().isNotFound());
		mvc.perform(delete("/api/v1/customers/{id}", id)).andExpect(status().isNotFound());
		assertTrue(customerQueries.findById(id).isEmpty());
		assertEquals(201, createCustomer("""
				{"name":"Nova","phone":"%s","email":"%s","document":"52998224725"}
				""".formatted(phone, email)).getResponse().getStatus());
	}

	@Test
	void listFiltersByPhoneAndNameAndPaginates() throws Exception {
		String tag = "Zq" + UUID.randomUUID().toString().substring(0, 8);
		String phone = uniquePhone();
		createCustomer("{\"name\":\"%s Beta\",\"phone\":\"%s\"}".formatted(tag, phone));
		createCustomer("{\"name\":\"%s Alfa\"}".formatted(tag));

		mvc.perform(get("/api/v1/customers").param("q", tag.toLowerCase()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.page.totalElements").value(2))
				.andExpect(jsonPath("$.content[0].name").value(tag + " Alfa"));
		mvc.perform(get("/api/v1/customers").param("q", tag).param("size", "1").param("page", "1"))
				.andExpect(jsonPath("$.content.length()").value(1))
				.andExpect(jsonPath("$.content[0].name").value(tag + " Beta"))
				.andExpect(jsonPath("$.page.totalPages").value(2));
		mvc.perform(get("/api/v1/customers").param("phone", "(%s) %s".formatted(phone.substring(0, 2), phone.substring(2))))
				.andExpect(jsonPath("$.page.totalElements").value(1))
				.andExpect(jsonPath("$.content[0].name").value(tag + " Beta"));
		mvc.perform(get("/api/v1/customers").param("q", "%"))
				.andExpect(jsonPath("$.page.totalElements").value(0));
	}

	@Test
	void deactivationIsReflectedInListAndSnapshot() throws Exception {
		UUID id = UUID.fromString(idFromLocation(createCustomer("{\"name\":\"Inativo " + UUID.randomUUID() + "\"}")));

		mvc.perform(post("/api/v1/customers/{id}/deactivation", id))
				.andExpect(status().isOk()).andExpect(jsonPath("$.active").value(false));
		assertEquals(false, customerQueries.findById(id).orElseThrow().active());

		mvc.perform(delete("/api/v1/customers/{id}/deactivation", id)).andExpect(status().isNoContent());
		assertTrue(customerQueries.findById(id).orElseThrow().active());
	}

	@Test
	void addressesPrimaryRuleAndSnapshot() throws Exception {
		UUID id = UUID.fromString(idFromLocation(createCustomer("{\"name\":\"End " + UUID.randomUUID() + "\"}")));
		assertNull(customerQueries.findById(id).orElseThrow().primaryAddress());

		UUID first = addAddress(id, "Rua A");
		UUID second = addAddress(id, "Rua B");

		mvc.perform(get("/api/v1/customers/{c}/addresses/{a}", id, first))
				.andExpect(jsonPath("$.primary").value(true))
				.andExpect(jsonPath("$.state").value("SP"))
				.andExpect(jsonPath("$.zipCode").value("01310100"));
		mvc.perform(get("/api/v1/customers/{c}/addresses/{a}", id, second))
				.andExpect(jsonPath("$.primary").value(false));
		assertEquals("Rua A", customerQueries.findById(id).orElseThrow().primaryAddress().street());

		mvc.perform(put("/api/v1/customers/{c}/addresses/{a}/primary", id, second))
				.andExpect(status().isOk()).andExpect(jsonPath("$.primary").value(true));
		mvc.perform(get("/api/v1/customers/{c}/addresses", id))
				.andExpect(jsonPath("$.length()").value(2))
				.andExpect(jsonPath("$[?(@.primary == true)].id").value(org.hamcrest.Matchers.contains(second.toString())));
		assertEquals(second, customerQueries.findById(id).orElseThrow().primaryAddress().id());

		mvc.perform(put("/api/v1/customers/{c}/addresses/{a}", id, second).contentType(MediaType.APPLICATION_JSON)
				.content(addressJson("Rua B2")))
				.andExpect(status().isOk()).andExpect(jsonPath("$.street").value("Rua B2"))
				.andExpect(jsonPath("$.primary").value(true));

		// excluir o principal promove o outro
		mvc.perform(delete("/api/v1/customers/{c}/addresses/{a}", id, second)).andExpect(status().isNoContent());
		mvc.perform(get("/api/v1/customers/{c}/addresses/{a}", id, second)).andExpect(status().isNotFound());
		assertEquals(first, customerQueries.findById(id).orElseThrow().primaryAddress().id());

		mvc.perform(post("/api/v1/customers/{c}/addresses", id).contentType(MediaType.APPLICATION_JSON)
				.content("{\"street\":\"X\"}"))
				.andExpect(status().isBadRequest());
		mvc.perform(post("/api/v1/customers/{c}/addresses", UUID.randomUUID()).contentType(MediaType.APPLICATION_JSON)
				.content(addressJson("Rua Z")))
				.andExpect(status().isNotFound());

		// excluir o cliente exclui os endereços junto
		mvc.perform(delete("/api/v1/customers/{id}", id)).andExpect(status().isNoContent());
		mvc.perform(get("/api/v1/customers/{c}/addresses", id)).andExpect(status().isNotFound());
	}

	private void assertCode(MvcResult result, int httpStatus, String code) throws Exception {
		assertEquals(httpStatus, result.getResponse().getStatus());
		String body = result.getResponse().getContentAsString();
		assertEquals(code, com.jayway.jsonpath.JsonPath.read(body, "$.code"));
	}

	private static String idFromLocation(MvcResult result) {
		String location = result.getResponse().getHeader("Location");
		return location.substring(location.lastIndexOf('/') + 1);
	}

}
