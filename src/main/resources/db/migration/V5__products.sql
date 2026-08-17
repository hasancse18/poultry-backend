-- V5: Product categories and products

CREATE TABLE product_categories (
    id              BIGSERIAL PRIMARY KEY,
    organization_id BIGINT NOT NULL,
    name            VARCHAR(100) NOT NULL,
    code            VARCHAR(50),
    status          VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at      TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by      VARCHAR(100),
    updated_by      VARCHAR(100),
    CONSTRAINT fk_product_categories_organization FOREIGN KEY (organization_id) REFERENCES organization (id),
    CONSTRAINT uk_product_categories_organization_code UNIQUE (organization_id, code),
    CONSTRAINT uk_product_categories_id_organization UNIQUE (id, organization_id),
    CONSTRAINT ck_product_categories_status CHECK (status IN ('ACTIVE', 'INACTIVE'))
);

CREATE INDEX idx_product_categories_organization ON product_categories (organization_id);
CREATE INDEX idx_product_categories_name ON product_categories (name);

CREATE TABLE products (
    id              BIGSERIAL PRIMARY KEY,
    organization_id BIGINT NOT NULL,
    category_id     BIGINT NOT NULL,
    name            VARCHAR(150) NOT NULL,
    sku             VARCHAR(100) NOT NULL,
    unit            VARCHAR(50),
    purchase_price  NUMERIC(14, 2) NOT NULL DEFAULT 0,
    selling_price   NUMERIC(14, 2) NOT NULL DEFAULT 0,
    status          VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at      TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by      VARCHAR(100),
    updated_by      VARCHAR(100),
    CONSTRAINT fk_products_organization FOREIGN KEY (organization_id) REFERENCES organization (id),
    CONSTRAINT fk_products_category FOREIGN KEY (category_id, organization_id) REFERENCES product_categories (id, organization_id),
    CONSTRAINT uk_products_organization_sku UNIQUE (organization_id, sku),
    CONSTRAINT uk_products_id_organization UNIQUE (id, organization_id),
    CONSTRAINT ck_products_purchase_price CHECK (purchase_price >= 0),
    CONSTRAINT ck_products_selling_price CHECK (selling_price >= 0),
    CONSTRAINT ck_products_status CHECK (status IN ('ACTIVE', 'INACTIVE'))
);

CREATE INDEX idx_products_organization ON products (organization_id);
CREATE INDEX idx_products_category ON products (category_id, organization_id);
CREATE INDEX idx_products_name ON products (name);
