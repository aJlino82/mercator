-- ADR-011: soft delete. deleted_at NULL = vivo. Unicidade passa a valer so entre registros vivos.
alter table product_category add column deleted_at timestamptz;
alter table product          add column deleted_at timestamptz;
alter table product_variant  add column deleted_at timestamptz;

alter table product_category drop constraint uk_product_category_name;
create unique index uk_product_category_name on product_category (name) where deleted_at is null;

alter table product_variant drop constraint uk_product_variant_sku;
alter table product_variant drop constraint uk_product_variant_name;
alter table product_variant drop constraint uk_product_variant_barcode;
create unique index uk_product_variant_sku     on product_variant (sku)              where deleted_at is null;
create unique index uk_product_variant_name    on product_variant (product_id, name) where deleted_at is null;
create unique index uk_product_variant_barcode on product_variant (barcode)          where deleted_at is null;
