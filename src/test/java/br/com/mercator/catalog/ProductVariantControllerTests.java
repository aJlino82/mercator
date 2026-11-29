package br.com.mercator.catalog;

import static org.hamcrest.Matchers.endsWith;
import static org.mockito.ArgumentMatchers.any;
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

import br.com.mercator.shared.BusinessRuleException;
import br.com.mercator.shared.Money;
import br.com.mercator.shared.NotFoundException;

@WebMvcTest(ProductVariantController.class)
@WithMockUser
class ProductVariantControllerTests {

	@Autowired
	MockMvc mvc;

	@MockitoBean
	ProductVariantService service;

	private final Product product = Product.create("Açaí", null, UUID.randomUUID(), SaleUnit.UNIT, true, Money.of("1"), null, null);

	private ProductVariant variant(String name, String price) {
		return product.addVariant(name, null, null, Money.of(price));
	}

	@Test
	void createReturns201WithLocation() throws Exception {
		ProductVariant v = variant("500 ml", "18.9");
		given(service.add(any(), any())).willReturn(v);

		mvc.perform(post("/api/v1/products/{id}/variants", product.id()).with(csrf())
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"name\":\"500 ml\",\"price\":\"18.90\"}"))
				.andExpect(status().isCreated())
				.andExpect(header().string("Location", endsWith("/variants/" + v.id())))
				.andExpect(jsonPath("$.price.amount").value("18.90"))
				.andExpect(jsonPath("$.active").value(true));
	}

	@Test
	void zeroPriceIsAccepted() throws Exception {
		given(service.add(any(), any())).willReturn(variant("Brinde", "0"));

		mvc.perform(post("/api/v1/products/{id}/variants", product.id()).with(csrf())
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"name\":\"Brinde\",\"price\":0}"))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.price.amount").value("0.00"));
	}

	@Test
	void invalidBodyReturns400() throws Exception {
		mvc.perform(post("/api/v1/products/{id}/variants", product.id()).with(csrf())
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"name\":\"\",\"price\":-1}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors").isArray());
	}

	@Test
	void duplicateNameReturns409() throws Exception {
		given(service.add(any(), any())).willThrow(new BusinessRuleException("VARIANT_NAME_TAKEN", "repetida"));

		mvc.perform(post("/api/v1/products/{id}/variants", product.id()).with(csrf())
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"name\":\"M\",\"price\":1}"))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("VARIANT_NAME_TAKEN"));
	}

	@Test
	void duplicateBarcodeAndLastActiveVariantReturn409() throws Exception {
		given(service.add(any(), any())).willThrow(new BusinessRuleException("BARCODE_TAKEN", "repetido"));
		UUID variantId = UUID.randomUUID();
		given(service.deactivate(product.id(), variantId))
				.willThrow(new BusinessRuleException("LAST_ACTIVE_VARIANT", "ultima"));

		mvc.perform(post("/api/v1/products/{id}/variants", product.id()).with(csrf())
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"name\":\"M\",\"barcode\":\"789\",\"price\":1}"))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("BARCODE_TAKEN"));
		mvc.perform(post("/api/v1/products/{id}/variants/{v}/deactivation", product.id(), variantId).with(csrf()))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("LAST_ACTIVE_VARIANT"));
	}

	@Test
	void listReturnsVariants() throws Exception {
		given(service.list(product.id())).willReturn(List.of(variant("M", "30"), variant("G", "35")));

		mvc.perform(get("/api/v1/products/{id}/variants", product.id()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(2))
				.andExpect(jsonPath("$[0].name").value("M"));
	}

	@Test
	void unknownVariantReturns404() throws Exception {
		UUID variantId = UUID.randomUUID();
		given(service.get(product.id(), variantId)).willThrow(new NotFoundException("Variação", variantId));

		mvc.perform(get("/api/v1/products/{id}/variants/{v}", product.id(), variantId))
				.andExpect(status().isNotFound());
	}

	@Test
	void deactivationAndReactivation() throws Exception {
		ProductVariant v = variant("M", "30");
		product.deactivateVariant(v.id());
		given(service.deactivate(product.id(), v.id())).willReturn(v);

		mvc.perform(post("/api/v1/products/{id}/variants/{v}/deactivation", product.id(), v.id()).with(csrf()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.active").value(false));
		mvc.perform(delete("/api/v1/products/{id}/variants/{v}/deactivation", product.id(), v.id()).with(csrf()))
				.andExpect(status().isNoContent());
	}


	@Test
	void deleteReturns204AndLastVariantReturns409() throws Exception {
		UUID ok = UUID.randomUUID();
		UUID last = UUID.randomUUID();
		org.mockito.BDDMockito.willThrow(new BusinessRuleException("LAST_VARIANT", "ultima"))
				.given(service).delete(product.id(), last);

		mvc.perform(delete("/api/v1/products/{id}/variants/{v}", product.id(), ok).with(csrf()))
				.andExpect(status().isNoContent());
		mvc.perform(delete("/api/v1/products/{id}/variants/{v}", product.id(), last).with(csrf()))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("LAST_VARIANT"));
	}

}
