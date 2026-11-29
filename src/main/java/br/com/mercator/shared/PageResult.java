package br.com.mercator.shared;

import java.util.List;
import java.util.function.Function;

/** Página de resultados, já no formato JSON da ADR-007 ({content, page}). Sem dependência de Spring. */
public record PageResult<T>(List<T> content, PageMetadata page) {

	public record PageMetadata(int size, int number, long totalElements, int totalPages) {
	}

	public <R> PageResult<R> map(Function<T, R> mapper) {
		return new PageResult<>(content.stream().map(mapper).toList(), page);
	}

}
