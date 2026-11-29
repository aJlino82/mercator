-- Modulo catalog: variacoes com preco proprio e atributos descritivos (ADR-005). Preco zero permitido.
create table product_variant (
    id         uuid          primary key,
    product_id uuid          not null references product (id),
    name       varchar(100)  not null,
    sku        varchar(60),
    price      numeric(12,2) not null,
    active     boolean       not null,
    created_at timestamptz   not null,
    updated_at timestamptz   not null,
    constraint uk_product_variant_sku unique (sku),
    constraint uk_product_variant_name unique (product_id, name),
    constraint ck_product_variant_price_non_negative check (price >= 0)
);

create index ix_product_variant_product on product_variant (product_id);

create table product_attribute (
    product_id uuid         not null references product (id),
    attr_key   varchar(60)  not null,
    attr_value varchar(200) not null,
    primary key (product_id, attr_key)
);
