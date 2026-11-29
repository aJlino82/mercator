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

import br.com.mercator.shared.NotFoundException;

@WebMvcTest(CustomerAddressController.class)
@WithMockUser
class CustomerAddressControllerTests {

	@Autowired
	MockMvc mvc;

	@MockitoBean
	CustomerAddressService service;

	private final UUID customerId = UUID.randomUUID();

	private CustomerAddress address() {
		return Customer.create(new CustomerData("Ana", null, null, null, null))
				.addAddress(new AddressData("Casa", "Rua A", "10", null, "Centro", "São Paulo", "SP", "01310100", null));
	}

	private static final String BODY = """
			{"label":"Casa","street":"Rua A","number":"10","district":"Centro","city":"São Paulo","state":"sp","zipCode":"01310-100"}
			""";

	@Test
	void createReturns201WithLocation() throws Exception {
		CustomerAddress a = address();
		given(service.add(eq(customerId), any())).willReturn(a);

		mvc.perform(post("/api/v1/customers/{c}/addresses", customerId).with(csrf())
				.contentType(MediaType.APPLICATION_JSON).content(BODY))
				.andExpect(status().isCreated())
				.andExpect(header().string("Location", endsWith("/addresses/" + a.id())))
				.andExpect(jsonPath("$.state").value("SP"))
				.andExpect(jsonPath("$.zipCode").value("01310100"))
				.andExpect(jsonPath("$.primary").value(true));
	}

	@Test
	void missingRequiredFieldsReturns400() throws Exception {
		mvc.perform(post("/api/v1/customers/{c}/addresses", customerId).with(csrf())
				.contentType(MediaType.APPLICATION_JSON).content("{\"label\":\"Casa\"}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION"))
				.andExpect(jsonPath("$.errors").isArray());
	}

	@Test
	void listAndGetReturnAddresses() throws Exception {
		CustomerAddress a = address();
		given(service.list(customerId)).willReturn(List.of(a));
		given(service.get(customerId, a.id())).willReturn(a);

		mvc.perform(get("/api/v1/customers/{c}/addresses", customerId))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[0].street").value("Rua A"));
		mvc.perform(get("/api/v1/customers/{c}/addresses/{a}", customerId, a.id()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(a.id().toString()));
	}

	@Test
	void putUpdatesAddress() throws Exception {
		CustomerAddress a = address();
		given(service.update(eq(customerId), eq(a.id()), any())).willReturn(a);

		mvc.perform(put("/api/v1/customers/{c}/addresses/{a}", customerId, a.id()).with(csrf())
				.contentType(MediaType.APPLICATION_JSON).content(BODY))
				.andExpect(status().isOk());
	}

	@Test
	void putPrimaryMarksAddress() throws Exception {
		CustomerAddress a = address();
		given(service.markPrimary(customerId, a.id())).willReturn(a);

		mvc.perform(put("/api/v1/customers/{c}/addresses/{a}/primary", customerId, a.id()).with(csrf()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.primary").value(true));
	}

	@Test
	void deleteReturns204AndUnknownReturns404() throws Exception {
		UUID id = UUID.randomUUID();
		UUID missing = UUID.randomUUID();
		org.mockito.BDDMockito.willThrow(new NotFoundException("Endereço", missing)).given(service)
				.delete(customerId, missing);

		mvc.perform(delete("/api/v1/customers/{c}/addresses/{a}", customerId, id).with(csrf()))
				.andExpect(status().isNoContent());
		mvc.perform(delete("/api/v1/customers/{c}/addresses/{a}", customerId, missing).with(csrf()))
				.andExpect(status().isNotFound());
	}

}
