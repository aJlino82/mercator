package br.com.mercator.customers;

import br.com.mercator.shared.Texts;
import java.util.Locale;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.mercator.shared.BusinessRuleException;
import br.com.mercator.shared.NotFoundException;
import br.com.mercator.shared.PageResult;
import br.com.mercator.shared.PageResult.PageMetadata;

/**
 * Casos de uso de cliente. A entidade garante as invariantes; aqui ficam as unicidades (precisam do banco).
 * Os valores são normalizados antes da checagem, senão "(11) 99999-0000" e "11999990000" passariam como diferentes.
 */
@Service
class CustomerService {

	private final CustomerRepository customers;

	CustomerService(CustomerRepository customers) {
		this.customers = customers;
	}

	@Transactional
	public Customer create(CustomerData data) {
		Customer customer = Customer.create(data);
		ensureUnique(customer.phone(), customer.email(), customer.document(), customer.id());
		return customers.save(customer);
	}

	@Transactional
	public Customer update(UUID id, CustomerData data) {
		Customer customer = get(id);
		// Checa antes de mutar: com a entidade já alterada, o flush automático da consulta estouraria no índice.
		ensureUnique(CustomerFields.phone(data.phone()), CustomerFields.email(data.email()),
				CustomerFields.document(data.document()), id);
		customer.update(data);
		return customers.save(customer);
	}

	/** Soft delete (ADR-011): exclui o cliente e seus endereços; telefone, e-mail e CPF ficam livres. */
	@Transactional
	public void delete(UUID id) {
		customers.delete(get(id));
	}

	/** Idempotente. */
	@Transactional
	public Customer activate(UUID id) {
		Customer customer = get(id);
		customer.activate();
		return customers.save(customer);
	}

	@Transactional
	public Customer deactivate(UUID id) {
		Customer customer = get(id);
		customer.deactivate();
		return customers.save(customer);
	}

	@Transactional(readOnly = true)
	public Customer get(UUID id) {
		return customers.findById(id).orElseThrow(() -> new NotFoundException("Cliente", id));
	}

	/** Filtros opcionais: telefone (qualquer formatação, comparado só pelos dígitos), trecho do nome e ativo. */
	@Transactional(readOnly = true)
	public PageResult<Customer> list(String phone, String q, Boolean active, int page, int size) {
		Specification<Customer> spec = (root, query, cb) -> cb.conjunction();
		String digits = Texts.digitsOrNull(phone);
		if (phone != null && !phone.isBlank()) {
			// Telefone informado sem dígitos nunca casa com ninguém.
			String wanted = digits == null ? "" : digits;
			spec = spec.and((root, query, cb) -> cb.equal(root.get("phone"), wanted));
		}
		if (q != null && !q.isBlank()) {
			String pattern = "%" + escapeLike(q.strip().toLowerCase(Locale.ROOT)) + "%";
			spec = spec.and((root, query, cb) -> cb.like(cb.lower(root.get("name")), pattern, '\\'));
		}
		if (active != null) {
			spec = spec.and((root, query, cb) -> cb.equal(root.get("active"), active));
		}
		Pageable pageable = PageRequest.of(page, size, Sort.by("name"));
		Page<Customer> result = customers.findAll(spec, pageable);
		return new PageResult<>(result.getContent(),
				new PageMetadata(result.getSize(), result.getNumber(), result.getTotalElements(), result.getTotalPages()));
	}

	private void ensureUnique(String phone, String email, String document, UUID selfId) {
		if (phone != null && customers.existsByPhoneAndIdNot(phone, selfId)) {
			throw new BusinessRuleException("CUSTOMER_PHONE_TAKEN", "Já existe cliente com o telefone: " + phone);
		}
		if (email != null && customers.existsByEmailAndIdNot(email, selfId)) {
			throw new BusinessRuleException("CUSTOMER_EMAIL_TAKEN", "Já existe cliente com o e-mail: " + email);
		}
		if (document != null && customers.existsByDocumentAndIdNot(document, selfId)) {
			throw new BusinessRuleException("CUSTOMER_DOCUMENT_TAKEN", "Já existe cliente com o CPF informado");
		}
	}

	private static String escapeLike(String text) {
		return text.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
	}

}
