package app.commerce.catalog;

import java.util.Optional;
import java.util.UUID;

/** Contrato público do catálogo (Facade, ISP): sales só precisa saber se o produto é vendável. */
public interface CatalogQueries {

	/** Produto existente E ativo (vendido sem variação); vazio caso contrário. */
	default Optional<ProductSnapshot> findSellable(UUID productId) {
		return findSellable(productId, null);
	}

	/**
	 * Vende o produto OU uma variação dele: com variantId, exige produto e variação ativos
	 * e o snapshot traz o preço da variação. variantId nulo equivale a vender o produto.
	 */
	Optional<ProductSnapshot> findSellable(UUID productId, UUID variantId);

}
