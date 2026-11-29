-- Modulo catalog (ADR-005/008). Dinheiro: numeric(12,2). Produto nunca e apagado, so inativado.
create table product_category (
    id          uuid         primary key,
    name        varchar(100) not null,
    description varchar(500),
    created_at  timestamptz  not null,
    constraint uk_product_category_name unique (name)
);

create table product (
    id                   uuid          primary key,
    category_id          uuid          not null references product_category (id),
    name                 varchar(150)  not null,
    description          varchar(1000),
    sku                  varchar(60),
    price                numeric(12,2) not null,
    sale_unit            varchar(20)   not null,
    active               boolean       not null,
    requires_preparation boolean       not null,
    created_at           timestamptz   not null,
    updated_at           timestamptz   not null,
    constraint uk_product_sku unique (sku),
    constraint ck_product_price_non_negative check (price >= 0),
    constraint ck_product_sale_unit check (sale_unit in ('UNIT', 'KILOGRAM', 'LITER', 'METER'))
);

create index ix_product_category on product (category_id);
create index ix_product_active_name on product (active, name);
