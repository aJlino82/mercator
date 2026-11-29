-- Modulo customers (ADR-012). Ja nasce com soft delete (ADR-011): deleted_at NULL = vivo.
-- Telefone, e-mail e CPF sao opcionais e unicos so entre registros vivos (NULL nao conflita).
create table customer (
    id         uuid         primary key,
    name       varchar(150) not null,
    phone      varchar(13),
    email      varchar(150),
    document   varchar(11),
    notes      varchar(500),
    active     boolean      not null,
    created_at timestamptz  not null,
    updated_at timestamptz  not null,
    deleted_at timestamptz
);

create unique index uk_customer_phone    on customer (phone)    where deleted_at is null;
create unique index uk_customer_email    on customer (email)    where deleted_at is null;
create unique index uk_customer_document on customer (document) where deleted_at is null;
create index ix_customer_name on customer (name);

-- Endereco principal (no maximo 1 por cliente) e regra do agregado Customer; nao ha indice unico
-- porque trocar o principal atualiza duas linhas na mesma transacao e indice parcial nao e adiavel.
create table customer_address (
    id             uuid         primary key,
    customer_id    uuid         not null references customer (id),
    label          varchar(50),
    street         varchar(150) not null,
    number         varchar(20)  not null,
    complement     varchar(100),
    district       varchar(100) not null,
    city           varchar(100) not null,
    state          varchar(2)   not null,
    zip_code       varchar(8)   not null,
    reference      varchar(200),
    is_primary     boolean      not null,
    created_at     timestamptz  not null,
    updated_at     timestamptz  not null,
    deleted_at     timestamptz
);

create index ix_customer_address_customer on customer_address (customer_id);
