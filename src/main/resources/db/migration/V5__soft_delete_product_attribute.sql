-- ADR-011: o Hibernate aplica @SoftDelete tambem a tabela da @ElementCollection do produto, entao ela ganha deleted_at.
-- Substituir os atributos "exclui" as linhas antigas e insere as novas: a chave primaria vira indice unico parcial.
alter table product_attribute add column deleted_at timestamptz;
alter table product_attribute drop constraint product_attribute_pkey;
create unique index uk_product_attribute_key on product_attribute (product_id, attr_key) where deleted_at is null;
