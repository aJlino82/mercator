package br.com.mercator.catalog;

import java.time.Instant;
import java.util.UUID;


record CategoryResponse(UUID id, String name, String description, Instant createdAt) {

	static CategoryResponse from(Category c) {
		return new CategoryResponse(c.id(), c.name(), c.description(), c.createdAt());
	}

}
