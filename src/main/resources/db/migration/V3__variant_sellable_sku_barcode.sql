-- ADR-010: toda venda aponta para uma variacao. Preco/SKU saem de product e ficam so em product_variant.

-- 1) variacoes existentes sem SKU ganham um gerado (formato do dominio: SKU-XXXXXXXX)
update product_variant
   set sku = 'SKU-' || upper(substr(replace(gen_random_uuid()::text, '-', ''), 1, 8))
 where sku is null;

-- 2) produtos sem nenhuma variacao ganham a variacao "Padrao" com o preco/SKU deles
insert into product_variant (id, product_id, name, sku, price, active, created_at, updated_at)
select gen_random_uuid(),
       p.id,
       'Padrão',
       case when p.sku is not null and not exists (select 1 from product_variant v where v.sku = p.sku)
            then p.sku
            else 'SKU-' || upper(substr(replace(gen_random_uuid()::text, '-', ''), 1, 8)) end,
       p.price,
       p.active,
       p.created_at,
       p.updated_at
  from product p
 where not exists (select 1 from product_variant v where v.product_id = p.id);

-- 3) o produto deixa de ter preco e SKU
alter table product drop constraint uk_product_sku;
alter table product drop constraint ck_product_price_non_negative;
alter table product drop column sku;
alter table product drop column price;

-- 4) SKU obrigatorio (unico global ja existe em uk_product_variant_sku); codigo de barras opcional e unico
alter table product_variant alter column sku set not null;
alter table product_variant add column barcode varchar(20);
alter table product_variant add constraint uk_product_variant_barcode unique (barcode);
