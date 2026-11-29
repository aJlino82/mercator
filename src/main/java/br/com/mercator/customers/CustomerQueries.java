package br.com.mercator.customers;

import java.util.Optional;
import java.util.UUID;

/** Contrato público de clientes (Facade, ISP): usado por sales para associar pedido e endereço de entrega. */
public interface CustomerQueries {

	/** Cliente vivo (não excluído), ativo ou não: quem decide se pode comprar é o chamador, via active. */
	Optional<CustomerSnapshot> findById(UUID id);

}
