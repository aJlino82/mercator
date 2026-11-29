package app.commerce.catalog.web;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import app.commerce.catalog.application.CategoryService;
import app.commerce.catalog.domain.Category;
import app.commerce.shared.BusinessRuleException;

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

}
