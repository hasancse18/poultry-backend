-- V6: Inventory and inventory transactions
--
-- Stock points: COMPANY stock has dealer_id NULL; DEALER stock has dealer_id NOT NULL.
-- Partial unique indexes (not a single composite) are used because PostgreSQL
-- treats NULLs as distinct in unique indexes, which would otherwise allow
-- duplicate COMPANY stock rows. Exactly one stock row exists per
-- (organization, product, stock point [, dealer]).
--
-- Concurrency: inventory carries a version column for optimistic locking, and
-- services must mutate stock via row locks (SELECT ... FOR UPDATE) or an atomic
-- guarded update (`UPDATE ... SET quantity = quantity - :q WHERE id = :id AND
-- quantity >= :q`). The `quantity >= 0` CHECK below is the final DB backstop.

CREATE TABLE inventory (
    id              BIGSERIAL PRIMARY KEY,
    organization_id BIGINT NOT NULL,
    product_id      BIGINT NOT NULL,
    stock_point     VARCHAR(20) NOT NULL DEFAULT 'COMPANY',
    dealer_id       BIGINT,
    quantity        NUMERIC(14, 2) NOT NULL DEFAULT 0,
    version         BIGINT NOT NULL DEFAULT 0,
    created_at      TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by      VARCHAR(100),
    updated_by      VARCHAR(100),
    CONSTRAINT fk_inventory_organization FOREIGN KEY (organization_id) REFERENCES organization (id),
    CONSTRAINT fk_inventory_product FOREIGN KEY (product_id, organization_id) REFERENCES products (id, organization_id),
    CONSTRAINT fk_inventory_dealer FOREIGN KEY (dealer_id, organization_id) REFERENCES dealers (id, organization_id),
    CONSTRAINT uk_inventory_id_organization UNIQUE (id, organization_id),
    CONSTRAINT ck_inventory_stock_point CHECK (stock_point IN ('COMPANY', 'DEALER')),
    CONSTRAINT ck_inventory_stock_owner CHECK (
        (stock_point = 'COMPANY' AND dealer_id IS NULL)
        OR (stock_point = 'DEALER' AND dealer_id IS NOT NULL)
    ),
    CONSTRAINT ck_inventory_quantity CHECK (quantity >= 0)
);

CREATE UNIQUE INDEX uq_inventory_company ON inventory (organization_id, product_id)
    WHERE stock_point = 'COMPANY';
CREATE UNIQUE INDEX uq_inventory_dealer ON inventory (organization_id, product_id, dealer_id)
    WHERE stock_point = 'DEALER';

CREATE INDEX idx_inventory_organization ON inventory (organization_id);
CREATE INDEX idx_inventory_product ON inventory (product_id, organization_id);
CREATE INDEX idx_inventory_dealer ON inventory (dealer_id, organization_id);

CREATE TABLE inventory_transactions (
    id               BIGSERIAL PRIMARY KEY,
    organization_id  BIGINT NOT NULL,
    product_id       BIGINT NOT NULL,
    inventory_id     BIGINT NOT NULL,
    dealer_id        BIGINT,
    type             VARCHAR(20) NOT NULL,
    quantity         NUMERIC(14, 2) NOT NULL,
    unit_cost        NUMERIC(14, 2),
    balance_after    NUMERIC(14, 2) NOT NULL,
    reference_type   VARCHAR(30),
    reference_id     BIGINT,
    transaction_date TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    remarks          TEXT,
    created_at       TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at       TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by       VARCHAR(100),
    updated_by       VARCHAR(100),
    CONSTRAINT fk_inventory_tx_organization FOREIGN KEY (organization_id) REFERENCES organization (id),
    CONSTRAINT fk_inventory_tx_product FOREIGN KEY (product_id, organization_id) REFERENCES products (id, organization_id),
    CONSTRAINT fk_inventory_tx_inventory FOREIGN KEY (inventory_id, organization_id) REFERENCES inventory (id, organization_id),
    CONSTRAINT fk_inventory_tx_dealer FOREIGN KEY (dealer_id, organization_id) REFERENCES dealers (id, organization_id),
    CONSTRAINT ck_inventory_tx_type CHECK (type IN ('PURCHASE', 'TRANSFER_IN', 'TRANSFER_OUT', 'SALE', 'RETURN', 'ADJUSTMENT')),
    CONSTRAINT ck_inventory_tx_quantity CHECK (quantity <> 0),
    CONSTRAINT ck_inventory_tx_balance CHECK (balance_after >= 0)
);

CREATE INDEX idx_inventory_tx_organization ON inventory_transactions (organization_id);
CREATE INDEX idx_inventory_tx_product ON inventory_transactions (product_id, organization_id);
CREATE INDEX idx_inventory_tx_inventory ON inventory_transactions (inventory_id, organization_id);
CREATE INDEX idx_inventory_tx_dealer ON inventory_transactions (dealer_id, organization_id);
CREATE INDEX idx_inventory_tx_org_date ON inventory_transactions (organization_id, transaction_date);
