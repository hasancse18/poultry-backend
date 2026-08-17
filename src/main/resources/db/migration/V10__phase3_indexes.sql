-- V10: Phase 3 status filter indexes for products and product categories.
-- Existing V3-V5 already index organization_id, dealer_id, category_id, name
-- and enforce composite tenant FKs plus (organization_id, sku) / (organization_id, code)
-- uniqueness (which provide the SKU lookup index). Status filtering is the only
-- common filter lacking a supporting index.

CREATE INDEX idx_products_status ON products (status);

CREATE INDEX idx_product_categories_status ON product_categories (status);
