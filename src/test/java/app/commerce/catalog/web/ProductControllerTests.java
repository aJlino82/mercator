package app.commerce.catalog.web;

import static org.hamcrest.Matchers.endsWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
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

import app.commerce.catalog.SaleUnit;
import app.commerce.catalog.application.ProductService;
import app.commerce.catalog.domain.Product;
import app.commerce.shared.BusinessRuleException;
import app.commerce.shared.Money;
import app.commerce.shared.NotFoundException;
import app.commerce.shared.PageResult;
import app.commerce.shared.PageResult.PageMetadata;

@WebMvcTest(ProductController.class)
@WithMockUser
class ProductControllerTests {

	@Autowired
	MockMvc mvc;

	@MockitoBean
	ProductService service;

	private final UUID categoryId = UUID.randomUUID();

	private Product product() {
		return Product.create("X-Burger", null, "SKU-1", categoryId, Money.of("25.90"), SaleUnit.UNIT, true);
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
				.andExpect(jsonPath("$.price.amount").value("25.90"))
				.andExpect(jsonPath("$.price.currency").value("BRL"))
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
	void deactivationAndReactivation() throws Exception {
		Product p = product();
		p.deactivate();
		given(service.deactivate(p.id())).willReturn(p);

		mvc.perform(post("/api/v1/products/{id}/deactivation", p.id()).with(csrf()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.active").value(false));
		mvc.perform(delete("/api/v1/products/{id}/deactivation", p.id()).with(csrf()))
				.andExpect(status().isNoContent());
	}

}
