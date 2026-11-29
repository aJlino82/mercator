package br.com.mercator.inventory;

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

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import br.com.mercator.shared.BusinessRuleException;
import br.com.mercator.shared.NotFoundException;
import br.com.mercator.shared.PageResult;
import br.com.mercator.shared.PageResult.PageMetadata;

@WebMvcTest(StockItemController.class)
@WithMockUser
class StockItemControllerTests {

	@Autowired
	MockMvc mvc;

	@MockitoBean
	StockService service;

	private static StockItem item(String minimum, String initial) {
		StockItem item = StockItem.create(UUID.randomUUID(), new BigDecimal(minimum));
		item.register(MovementType.ENTRY, new BigDecimal(initial), null);
		return item;
	}

	@Test
	void createReturns201WithLocationAndFlags() throws Exception {
		StockItem item = item("5", "3");
		given(service.create(eq(item.variantId()), any(), any())).willReturn(item);

		mvc.perform(post("/api/v1/stock-items").with(csrf()).contentType(MediaType.APPLICATION_JSON)
				.content("{\"variantId\":\"%s\",\"initialQuantity\":3,\"minimum\":5}".formatted(item.variantId())))
				.andExpect(status().isCreated())
				.andExpect(header().string("Location", endsWith("/api/v1/stock-items/" + item.id())))
				.andExpect(jsonPath("$.quantity").value(3.0))
				.andExpect(jsonPath("$.negative").value(false))
				.andExpect(jsonPath("$.belowMinimum").value(true));
	}

	@Test
	void createValidatesBody() throws Exception {
		mvc.perform(post("/api/v1/stock-items").with(csrf()).contentType(MediaType.APPLICATION_JSON).content("{}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors[0].field").value("variantId"));
		mvc.perform(post("/api/v1/stock-items").with(csrf()).contentType(MediaType.APPLICATION_JSON)
				.content("{\"variantId\":\"%s\",\"initialQuantity\":-1}".formatted(UUID.randomUUID())))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors[0].field").value("initialQuantity"));
		mvc.perform(post("/api/v1/stock-items").with(csrf()).contentType(MediaType.APPLICATION_JSON)
				.content("{\"variantId\":\"%s\",\"minimum\":1.0001}".formatted(UUID.randomUUID())))
				.andExpect(status().isBadRequest());
	}

	@Test
	void duplicateReturns409AndMissingVariantReturns404() throws Exception {
		UUID variantId = UUID.randomUUID();
		String body = "{\"variantId\":\"%s\"}".formatted(variantId);
		given(service.create(eq(variantId), any(), any()))
				.willThrow(new BusinessRuleException("STOCK_ITEM_EXISTS", "já controlado"))
				.willThrow(new NotFoundException("Variação", variantId));

		mvc.perform(post("/api/v1/stock-items").with(csrf()).contentType(MediaType.APPLICATION_JSON).content(body))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("STOCK_ITEM_EXISTS"));
		mvc.perform(post("/api/v1/stock-items").with(csrf()).contentType(MediaType.APPLICATION_JSON).content(body))
				.andExpect(status().isNotFound());
	}

	@Test
	void getListAndPassFilters() throws Exception {
		StockItem item = item("0", "2");
		given(service.get(item.id())).willReturn(item);
		given(service.list(eq(item.variantId()), eq(true), eq(0), eq(20)))
				.willReturn(new PageResult<>(List.of(item), new PageMetadata(20, 0, 1, 1)));

		mvc.perform(get("/api/v1/stock-items/{id}", item.id()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.variantId").value(item.variantId().toString()));
		mvc.perform(get("/api/v1/stock-items").param("variantId", item.variantId().toString())
				.param("belowMinimum", "true"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content[0].id").value(item.id().toString()))
				.andExpect(jsonPath("$.page.totalElements").value(1));
		mvc.perform(get("/api/v1/stock-items").param("size", "101")).andExpect(status().isBadRequest());
	}

	@Test
	void unknownIdReturns404ProblemDetail() throws Exception {
		UUID id = UUID.randomUUID();
		given(service.get(id)).willThrow(new NotFoundException("Item de estoque", id));

		mvc.perform(get("/api/v1/stock-items/{id}", id))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.type").value("/problems/not-found"));
	}

	@Test
	void putChangesMinimum() throws Exception {
		StockItem item = item("0", "2");
		given(service.updateMinimum(eq(item.id()), eq(new BigDecimal("4")))).willReturn(item);

		mvc.perform(put("/api/v1/stock-items/{id}", item.id()).with(csrf()).contentType(MediaType.APPLICATION_JSON)
				.content("{\"minimum\":4}"))
				.andExpect(status().isOk());
		mvc.perform(put("/api/v1/stock-items/{id}", item.id()).with(csrf()).contentType(MediaType.APPLICATION_JSON)
				.content("{}"))
				.andExpect(status().isBadRequest());
	}

	@Test
	void optimisticLockConflictReturns409() throws Exception {
		UUID id = UUID.randomUUID();
		given(service.updateMinimum(eq(id), any()))
				.willThrow(new ObjectOptimisticLockingFailureException(StockItem.class, id));

		mvc.perform(put("/api/v1/stock-items/{id}", id).with(csrf()).contentType(MediaType.APPLICATION_JSON)
				.content("{\"minimum\":4}"))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("CONCURRENT_UPDATE"));
	}

	@Test
	void deleteReturns204AndUnknownReturns404() throws Exception {
		UUID id = UUID.randomUUID();
		UUID missing = UUID.randomUUID();
		org.mockito.BDDMockito.willThrow(new NotFoundException("Item de estoque", missing)).given(service)
				.delete(missing);

		mvc.perform(delete("/api/v1/stock-items/{id}", id).with(csrf())).andExpect(status().isNoContent());
		mvc.perform(delete("/api/v1/stock-items/{id}", missing).with(csrf())).andExpect(status().isNotFound());
	}

	@Test
	void movementReturns201WithMovementAndItemFlags() throws Exception {
		StockItem item = item("5", "10");
		StockMovement movement = item.register(MovementType.LOSS, new BigDecimal("8"), "quebra");
		given(service.register(eq(item.id()), eq(MovementType.LOSS), eq(new BigDecimal("8")), eq("quebra")))
				.willReturn(new StockService.MovementResult(item, movement));

		mvc.perform(post("/api/v1/stock-items/{id}/movements", item.id()).with(csrf())
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"type\":\"LOSS\",\"quantity\":8,\"reason\":\"quebra\"}"))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.movement.type").value("LOSS"))
				.andExpect(jsonPath("$.movement.quantity").value(-8.0))
				.andExpect(jsonPath("$.movement.resultingQuantity").value(2.0))
				.andExpect(jsonPath("$.stockItem.belowMinimum").value(true))
				.andExpect(jsonPath("$.stockItem.negative").value(false));
	}

	@Test
	void saleTypeIsNotAcceptedByTheApi() throws Exception {
		mvc.perform(post("/api/v1/stock-items/{id}/movements", UUID.randomUUID()).with(csrf())
				.contentType(MediaType.APPLICATION_JSON).content("{\"type\":\"SALE\",\"quantity\":1}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION"));
	}

	@Test
	void movementBodyIsValidated() throws Exception {
		mvc.perform(post("/api/v1/stock-items/{id}/movements", UUID.randomUUID()).with(csrf())
				.contentType(MediaType.APPLICATION_JSON).content("{\"quantity\":1}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors[0].field").value("type"));
		mvc.perform(post("/api/v1/stock-items/{id}/movements", UUID.randomUUID()).with(csrf())
				.contentType(MediaType.APPLICATION_JSON).content("{\"type\":\"ENTRY\"}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors[0].field").value("quantity"));
	}

	@Test
	void listMovementsIsPaged() throws Exception {
		StockItem item = item("0", "10");
		StockMovement movement = item.register(MovementType.ADJUSTMENT, new BigDecimal("7"), null);
		given(service.listMovements(item.id(), 0, 20))
				.willReturn(new PageResult<>(List.of(movement), new PageMetadata(20, 0, 1, 1)));

		mvc.perform(get("/api/v1/stock-items/{id}/movements", item.id()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content[0].type").value("ADJUSTMENT"))
				.andExpect(jsonPath("$.content[0].quantity").value(-3.0));
	}

}
