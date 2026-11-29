package br.com.mercator.catalog;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

record CategoryRequest(
		@NotBlank @Size(max = 100) String name,
		@Size(max = 500) String description) {
}
