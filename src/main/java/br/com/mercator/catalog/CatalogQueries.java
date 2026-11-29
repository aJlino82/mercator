package br.com.mercator.catalog;

import java.util.Optional;
import java.util.UUID;

/** Contrato público do catálogo (Facade, ISP): toda venda aponta para uma variação (ADR-010). */
public interface CatalogQueries {

	/** Produto e variação existentes E ativos; vazio se faltar qualquer um (variantId nulo = vazio). */
	Optional<ProductSnapshot> findSellable(UUID productId, UUID variantId);

	/** Busca do leitor de código de barras: variação ativa de produto ativo; vazio caso contrário. */
	Optional<ProductSnapshot> findSellableByBarcode(String barcode);


	/** A variação existe e está viva (não excluída), ativa ou não; usado por módulos que guardam dados por variação. */
	boolean variantExists(UUID variantId);

}
