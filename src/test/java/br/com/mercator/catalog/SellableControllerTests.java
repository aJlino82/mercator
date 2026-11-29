package br.com.mercator.catalog;

import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import br.com.mercator.shared.Money;

@WebMvcTest(SellableController.class)
@WithMockUser
class SellableControllerTests {

	@Autowired
	MockMvc mvc;

	@MockitoBean
	CatalogQueries queries;

	@Test
	void returnsSellableByBarcode() throws Exception {
		UUID productId = UUID.randomUUID();
		UUID variantId = UUID.randomUUID();
		given(queries.findSellableByBarcode("7891000100103")).willReturn(Optional.of(new ProductSnapshot(
				productId, "Coca-Cola", Money.of("6"), SaleUnit.UNIT, false, variantId, "Lata 350 ml", "COCA-350")));

		mvc.perform(get("/api/v1/sellables").param("barcode", "7891000100103"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.variantId").value(variantId.toString()))
				.andExpect(jsonPath("$.sku").value("COCA-350"))
				.andExpect(jsonPath("$.price.amount").value("6.00"));
	}

	@Test
	void unknownBarcodeReturns404ProblemDetail() throws Exception {
		given(queries.findSellableByBarcode("000")).willReturn(Optional.empty());

		mvc.perform(get("/api/v1/sellables").param("barcode", "000"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.type").value("/problems/not-found"));
	}

}
