CREATE EXTENSION IF NOT EXISTS pg_trgm;

ALTER TABLE product_variant
    -- Shown instead of "out of stock"; such a variant cannot be ordered.
    ADD COLUMN coming_soon boolean NOT NULL DEFAULT false,
    -- Name, code and brand in lower case without accents, written by the application.
    ADD COLUMN search_text text NOT NULL DEFAULT '';

CREATE EXTENSION IF NOT EXISTS unaccent;

UPDATE product_variant v
   SET search_text = lower(unaccent(concat_ws(' ', p.name, v.name, v.sku, b.name)))
  FROM product p JOIN brand b ON b.id = p.brand_id
 WHERE p.id = v.product_id;

DROP EXTENSION unaccent;

ALTER TABLE product_variant ALTER COLUMN coming_soon DROP DEFAULT, ALTER COLUMN search_text DROP DEFAULT;

CREATE INDEX idx_product_variant_specs ON product_variant USING gin (specs jsonb_path_ops);
CREATE INDEX idx_product_variant_search ON product_variant USING gin (search_text gin_trgm_ops);
