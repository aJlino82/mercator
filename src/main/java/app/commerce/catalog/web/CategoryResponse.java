package app.commerce.catalog.web;

import java.time.Instant;
import java.util.UUID;

import app.commerce.catalog.domain.Category;

record CategoryResponse(UUID id, String name, String description, Instant createdAt) {

	static CategoryResponse from(Category c) {
		return new CategoryResponse(c.id(), c.name(), c.description(), c.createdAt());
	}

}
