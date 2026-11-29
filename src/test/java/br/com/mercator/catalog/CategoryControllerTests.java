package br.com.mercator.catalog;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import br.com.mercator.shared.BusinessRuleException;

@WebMvcTest(CategoryController.class)
@WithMockUser
class CategoryControllerTests {

	@Autowired
	MockMvc mvc;

	@MockitoBean
	CategoryService service;

	@Test
	void createReturns201WithLocation() throws Exception {
		Category c = Category.create("Lanches", null);
		given(service.create(any(), any())).willReturn(c);

		mvc.perform(post("/api/v1/product-categories").with(csrf()).contentType(MediaType.APPLICATION_JSON)
				.content("{\"name\":\"Lanches\"}"))
				.andExpect(status().isCreated())
				.andExpect(header().exists("Location"))
				.andExpect(jsonPath("$.name").value("Lanches"));
	}

	@Test
	void blankNameReturns400() throws Exception {
		mvc.perform(post("/api/v1/product-categories").with(csrf()).contentType(MediaType.APPLICATION_JSON)
				.content("{\"name\":\" \"}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors[0].field").value("name"));
	}

	@Test
	void duplicateNameReturns409() throws Exception {
		given(service.create(any(), any())).willThrow(new BusinessRuleException("CATEGORY_NAME_TAKEN", "repetida"));

		mvc.perform(post("/api/v1/product-categories").with(csrf()).contentType(MediaType.APPLICATION_JSON)
				.content("{\"name\":\"Lanches\"}"))
				.andExpect(status().isConflict());
	}


	@Test
	void deleteReturns204() throws Exception {
		UUID id = UUID.randomUUID();
		mvc.perform(delete("/api/v1/product-categories/{id}", id).with(csrf())).andExpect(status().isNoContent());
		org.mockito.BDDMockito.then(service).should().delete(id);
	}

	@Test
	void deleteWithProductsReturns409AndUnknownReturns404() throws Exception {
		UUID busy = UUID.randomUUID();
		UUID missing = UUID.randomUUID();
		org.mockito.BDDMockito.willThrow(new BusinessRuleException("CATEGORY_HAS_PRODUCTS", "tem produtos"))
				.given(service).delete(busy);
		org.mockito.BDDMockito.willThrow(new br.com.mercator.shared.NotFoundException("Categoria", missing))
				.given(service).delete(missing);

		mvc.perform(delete("/api/v1/product-categories/{id}", busy).with(csrf()))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.code").value("CATEGORY_HAS_PRODUCTS"));
		mvc.perform(delete("/api/v1/product-categories/{id}", missing).with(csrf()))
				.andExpect(status().isNotFound());
	}

}
