package br.com.mercator.catalog;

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
import br.com.mercator.shared.Money;
import br.com.mercator.shared.NotFoundException;
import br.com.mercator.shared.PageResult;
import br.com.mercator.shared.PageResult.PageMetadata;

@WebMvcTest(ProductController.class)
@WithMockUser
class ProductControllerTests {

	@Autowired
	MockMvc mvc;

	@MockitoBean
	ProductService service;

	private final UUID categoryId = UUID.randomUUID();

	private Product product() {
		return Product.create("X-Burger", null, categoryId, SaleUnit.UNIT, true, Money.of("25.90"), "SKU-1", null);
	}

	private String body(String name, String price) {
		return """
				{"name":"%s","categoryId":"%s","price":%s,"saleUnit":"UNIT","requiresPreparation":true}
				""".formatted(name, categoryId, price);
	}

	@Test
	void createReturns201WithLocation() throws Exception {
		Product p = product();
		given(service.create(any())).willReturn(p);

		mvc.perform(post("/api/v1/products").with(csrf()).contentType(MediaType.APPLICATION_JSON)
				.content(body("X-Burger", "\"25.90\"")))
				.andExpect(status().isCreated())
				.andExpect(header().string("Location", endsWith("/api/v1/products/" + p.id())))
				.andExpect(jsonPath("$.variants[0].price.amount").value("25.90"))
				.andExpect(jsonPath("$.variants[0].name").value("Padrão"))
				.andExpect(jsonPath("$.active").value(true));
	}

	@Test
	void invalidBodyReturns400ProblemDetailWithErrors() throws Exception {
		mvc.perform(post("/api/v1/products").with(csrf()).contentType(MediaType.APPLICATION_JSON)
				.content(body("", "-1")))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.type").value("/problems/validation"))
				.andExpect(jsonPath("$.code").value("VALIDATION"))
				.andExpect(jsonPath("$.errors").isArray());
	}

	@Test
	void notFoundReturns404ProblemDetail() throws Exception {
		UUID id = UUID.randomUUID();
		given(service.get(id)).willThrow(new NotFoundException("Produto", id));

		mvc.perform(get("/api/v1/products/{id}", id))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.type").value("/problems/not-found"))
				.andExpect(jsonPath("$.status").value(404));
	}

	@Test
	void conflictReturns409() throws Exception {
		given(service.create(any())).willThrow(new BusinessRuleException("SKU_TAKEN", "SKU repetido"));

		mvc.perform(post("/api/v1/products").with(csrf()).contentType(MediaType.APPLICATION_JSON)
				.content(body("X-Burger", "25.90")))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("SKU_TAKEN"));
	}

	@Test
	void listReturnsPagedFormat() throws Exception {
		given(service.list(eq(true), eq(0), eq(20)))
				.willReturn(new PageResult<>(List.of(product()), new PageMetadata(20, 0, 1, 1)));

		mvc.perform(get("/api/v1/products").param("active", "true"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content[0].name").value("X-Burger"))
				.andExpect(jsonPath("$.page.totalElements").value(1))
				.andExpect(jsonPath("$.page.size").value(20));
	}

	@Test
	void sizeAbove100Returns400() throws Exception {
		mvc.perform(get("/api/v1/products").param("size", "101"))
				.andExpect(status().isBadRequest());
	}

	@Test
	void putAttributesReplacesAndReturnsProduct() throws Exception {
		Product p = product();
		p.replaceAttributes(java.util.Map.of("cor", "azul"));
		given(service.replaceAttributes(eq(p.id()), any())).willReturn(p);

		mvc.perform(put("/api/v1/products/{id}/attributes", p.id()).with(csrf())
				.contentType(MediaType.APPLICATION_JSON).content("{\"cor\":\"azul\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.attributes.cor").value("azul"));
	}

	@Test
	void deactivationAndReactivation()throws Exception {
		Product p = product();
		p.deactivate();
		given(service.deactivate(p.id())).willReturn(p);

		mvc.perform(post("/api/v1/products/{id}/deactivation", p.id()).with(csrf()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.active").value(false));
		mvc.perform(delete("/api/v1/products/{id}/deactivation", p.id()).with(csrf()))
				.andExpect(status().isNoContent());
	}


	@Test
	void missingPriceReturns400ButZeroIsAccepted() throws Exception {
		mvc.perform(post("/api/v1/products").with(csrf()).contentType(MediaType.APPLICATION_JSON)
				.content("{\"name\":\"X\",\"categoryId\":\"%s\",\"saleUnit\":\"UNIT\"}".formatted(categoryId)))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors[0].field").value("price"));

		given(service.create(any())).willReturn(Product.create("X", null, categoryId, SaleUnit.UNIT, false,
				Money.ZERO, null, null));
		mvc.perform(post("/api/v1/products").with(csrf()).contentType(MediaType.APPLICATION_JSON)
				.content(body("X", "0")))
				.andExpect(status().isCreated());
	}

	@Test
	void deleteReturns204AndUnknownReturns404() throws Exception {
		UUID id = UUID.randomUUID();
		UUID missing = UUID.randomUUID();
		org.mockito.BDDMockito.willThrow(new NotFoundException("Produto", missing)).given(service).delete(missing);

		mvc.perform(delete("/api/v1/products/{id}", id).with(csrf())).andExpect(status().isNoContent());
		mvc.perform(delete("/api/v1/products/{id}", missing).with(csrf())).andExpect(status().isNotFound());
	}

}
