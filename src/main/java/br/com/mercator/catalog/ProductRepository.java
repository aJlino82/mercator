package br.com.mercator.catalog;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface ProductRepository extends JpaRepository<Product, UUID> {

	/** Há produto vivo nesta categoria? */
	boolean existsByCategoryId(UUID categoryId);

	Page<Product> findByActive(boolean active, Pageable pageable);

	/** Produto que contém a variação com este código de barras. */
	@Query("select p from Product p join p.variants v where v.barcode = :barcode")
	Optional<Product> findByVariantBarcode(@Param("barcode") String barcode);

	/** Há outra variação (id diferente de exceptId) com este SKU? */
	@Query("select count(v) > 0 from ProductVariant v where v.sku = :sku and v.id <> :exceptId")
	boolean variantSkuTaken(@Param("sku") String sku, @Param("exceptId") UUID exceptId);

	/** Há outra variação (id diferente de exceptId) com este código de barras? */
	@Query("select count(v) > 0 from ProductVariant v where v.barcode = :barcode and v.id <> :exceptId")
	boolean variantBarcodeTaken(@Param("barcode") String barcode, @Param("exceptId") UUID exceptId);


	/** Há variação viva com este id, dentro de produto vivo? */
	@Query("select count(v) > 0 from Product p join p.variants v where v.id = :variantId")
	boolean variantExists(@Param("variantId") UUID variantId);

}
