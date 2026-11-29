package br.com.mercator.shared;

/** Recurso inexistente. Convertida em 404 pelo advice global. */
public class NotFoundException extends RuntimeException {

	public NotFoundException(String resource, Object id) {
		super(resource + " não encontrado: " + id);
	}

}
