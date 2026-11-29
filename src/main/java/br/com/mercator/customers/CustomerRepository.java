package br.com.mercator.customers;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

/** Consultas só veem clientes vivos (o @SoftDelete filtra deleted_at). */
interface CustomerRepository extends JpaRepository<Customer, UUID>, JpaSpecificationExecutor<Customer> {

	/** Há outro cliente (id diferente de exceptId) com este telefone? */
	boolean existsByPhoneAndIdNot(String phone, UUID exceptId);

	boolean existsByEmailAndIdNot(String email, UUID exceptId);

	boolean existsByDocumentAndIdNot(String document, UUID exceptId);

}
