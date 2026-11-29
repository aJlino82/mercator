-- Modulo inventory (ADR-013). variant_id aponta para catalog sem FK (fronteira do Modulith; a existencia
-- da variacao e validada via CatalogQueries). StockItem tem soft delete (ADR-011) e @Version.
create table stock_item (
    id         uuid           primary key,
    variant_id uuid           not null,
    quantity   numeric(12, 3) not null,
    minimum    numeric(12, 3) not null check (minimum >= 0),
    version    bigint         not null,
    created_at timestamptz    not null,
    updated_at timestamptz    not null,
    deleted_at timestamptz
);

create unique index uk_stock_item_variant on stock_item (variant_id) where deleted_at is null;

-- Razao imutavel: nunca editada nem excluida, por isso sem deleted_at (excecao explicita ao ADR-011).
-- quantity e o delta com sinal (ENTRY +, LOSS/SALE -, ADJUSTMENT = contagem - saldo anterior).
create table stock_movement (
    id                 uuid           primary key,
    stock_item_id      uuid           not null references stock_item (id),
    type               varchar(20)    not null check (type in ('ENTRY', 'ADJUSTMENT', 'LOSS', 'SALE')),
    quantity           numeric(12, 3) not null,
    resulting_quantity numeric(12, 3) not null,
    reason             varchar(200),
    created_at         timestamptz    not null
);

create index ix_stock_movement_item on stock_movement (stock_item_id, created_at desc);
