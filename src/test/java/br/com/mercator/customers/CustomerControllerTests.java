package br.com.mercator.customers;

import static org.hamcrest.Matchers.endsWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import br.com.mercator.shared.BusinessRuleException;
import br.com.mercator.shared.NotFoundException;
import br.com.mercator.shared.PageResult;
import br.com.mercator.shared.PageResult.PageMetadata;

@WebMvcTest(CustomerController.class)
@WithMockUser
class CustomerControllerTests {

	@Autowired
	MockMvc mvc;

	@MockitoBean
	CustomerService service;

	private Customer customer() {
		Customer c = Customer.create(new CustomerData("Ana", "(11) 99999-0000", "ana@email.com", null, null));
		c.addAddress(new AddressData("Casa", "Rua A", "10", null, "Centro", "São Paulo", "SP", "01310100", null));
		return c;
	}

	private static final String BODY = """
			{"name":"Ana","phone":"(11) 99999-0000","email":"ana@email.com"}
			""";

	@Test
	void createReturns201WithLocationAndNormalizedData() throws Exception {
		Customer c = customer();
		given(service.create(any())).willReturn(c);

		mvc.perform(post("/api/v1/customers").with(csrf()).contentType(MediaType.APPLICATION_JSON).content(BODY))
				.andExpect(status().isCreated())
				.andExpect(header().string("Location", endsWith("/api/v1/customers/" + c.id())))
				.andExpect(jsonPath("$.phone").value("11999990000"))
				.andExpect(jsonPath("$.active").value(true))
				.andExpect(jsonPath("$.addresses[0].primary").value(true));
	}

	@Test
	void blankNameReturns400ProblemDetailWithErrors() throws Exception {
		mvc.perform(post("/api/v1/customers").with(csrf()).contentType(MediaType.APPLICATION_JSON)
				.content("{\"name\":\"\"}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.type").value("/problems/validation"))
				.andExpect(jsonPath("$.errors[0].field").value("name"));
	}

	@Test
	void domainValidationReturns400() throws Exception {
		given(service.create(any())).willThrow(new IllegalArgumentException("CPF inválido"));

		mvc.perform(post("/api/v1/customers").with(csrf()).contentType(MediaType.APPLICATION_JSON).content(BODY))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION"))
				.andExpect(jsonPath("$.detail").value("CPF inválido"));
	}

	@Test
	void duplicatePhoneReturns409() throws Exception {
		given(service.create(any())).willThrow(new BusinessRuleException("CUSTOMER_PHONE_TAKEN", "telefone repetido"));

		mvc.perform(post("/api/v1/customers").with(csrf()).contentType(MediaType.APPLICATION_JSON).content(BODY))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("CUSTOMER_PHONE_TAKEN"));
	}

	@Test
	void notFoundReturns404ProblemDetail() throws Exception {
		UUID id = UUID.randomUUID();
		given(service.get(id)).willThrow(new NotFoundException("Cliente", id));

		mvc.perform(get("/api/v1/customers/{id}", id))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.type").value("/problems/not-found"));
	}

	@Test
	void listPassesFiltersAndReturnsPagedFormat() throws Exception {
		given(service.list(eq("11999990000"), eq("an"), eq(null), eq(0), eq(20)))
				.willReturn(new PageResult<>(List.of(customer()), new PageMetadata(20, 0, 1, 1)));

		mvc.perform(get("/api/v1/customers").param("phone", "11999990000").param("q", "an"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content[0].name").value("Ana"))
				.andExpect(jsonPath("$.page.totalElements").value(1));
	}

	@Test
	void sizeAbove100Returns400() throws Exception {
		mvc.perform(get("/api/v1/customers").param("size", "101")).andExpect(status().isBadRequest());
	}

	@Test
	void putUpdatesCustomer() throws Exception {
		Customer c = customer();
		given(service.update(eq(c.id()), any())).willReturn(c);

		mvc.perform(put("/api/v1/customers/{id}", c.id()).with(csrf()).contentType(MediaType.APPLICATION_JSON)
				.content(BODY))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.email").value("ana@email.com"));
	}

	@Test
	void deactivationAndReactivation() throws Exception {
		Customer c = customer();
		c.deactivate();
		given(service.deactivate(c.id())).willReturn(c);

		mvc.perform(post("/api/v1/customers/{id}/deactivation", c.id()).with(csrf()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.active").value(false));
		mvc.perform(delete("/api/v1/customers/{id}/deactivation", c.id()).with(csrf()))
				.andExpect(status().isNoContent());
	}

	@Test
	void deleteReturns204AndUnknownReturns404() throws Exception {
		UUID id = UUID.randomUUID();
		UUID missing = UUID.randomUUID();
		org.mockito.BDDMockito.willThrow(new NotFoundException("Cliente", missing)).given(service).delete(missing);

		mvc.perform(delete("/api/v1/customers/{id}", id).with(csrf())).andExpect(status().isNoContent());
		mvc.perform(delete("/api/v1/customers/{id}", missing).with(csrf())).andExpect(status().isNotFound());
	}

}
