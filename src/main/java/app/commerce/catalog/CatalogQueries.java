package app.commerce.catalog;

import java.util.Optional;
import java.util.UUID;

/** Contrato público do catálogo (Facade, ISP): sales só precisa saber se o produto é vendável. */
public interface CatalogQueries {

	/** Produto existente E ativo; vazio caso contrário. */
	Optional<ProductSnapshot> findSellable(UUID productId);

}
