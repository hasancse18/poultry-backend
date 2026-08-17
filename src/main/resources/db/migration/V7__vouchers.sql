-- V7: Vouchers, voucher items, and concurrency-safe document numbering
--
-- Monetary integrity is enforced at the DB level: discount cannot exceed
-- subtotal and total_amount must exactly equal subtotal - discount.
-- A posted voucher can never be hard-deleted: ledger entries (V8) and
-- inventory transactions link back to it via typed FKs (RESTRICT).

CREATE TABLE vouchers (
    id              BIGSERIAL PRIMARY KEY,
    organization_id BIGINT NOT NULL,
    dealer_id       BIGINT NOT NULL,
    farmer_id       BIGINT NOT NULL,
    voucher_number  VARCHAR(50) NOT NULL,
    voucher_date    DATE NOT NULL,
    subtotal        NUMERIC(14, 2) NOT NULL DEFAULT 0,
    discount        NUMERIC(14, 2) NOT NULL DEFAULT 0,
    total_amount    NUMERIC(14, 2) NOT NULL DEFAULT 0,
    status          VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
    version         BIGINT NOT NULL DEFAULT 0,
    created_at      TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by      VARCHAR(100),
    updated_by      VARCHAR(100),
    CONSTRAINT fk_vouchers_organization FOREIGN KEY (organization_id) REFERENCES organization (id),
    CONSTRAINT fk_vouchers_dealer FOREIGN KEY (dealer_id, organization_id) REFERENCES dealers (id, organization_id),
    CONSTRAINT fk_vouchers_farmer FOREIGN KEY (farmer_id, organization_id) REFERENCES farmers (id, organization_id),
    CONSTRAINT uk_vouchers_organization_number UNIQUE (organization_id, voucher_number),
    CONSTRAINT uk_vouchers_id_organization UNIQUE (id, organization_id),
    CONSTRAINT ck_vouchers_status CHECK (status IN ('DRAFT', 'CONFIRMED', 'POSTED', 'CANCELLED')),
    CONSTRAINT ck_vouchers_subtotal CHECK (subtotal >= 0),
    CONSTRAINT ck_vouchers_discount CHECK (discount >= 0 AND discount <= subtotal),
    CONSTRAINT ck_vouchers_total CHECK (total_amount = subtotal - discount)
);

CREATE INDEX idx_vouchers_organization ON vouchers (organization_id);
CREATE INDEX idx_vouchers_dealer ON vouchers (dealer_id, organization_id);
CREATE INDEX idx_vouchers_farmer ON vouchers (farmer_id, organization_id);
CREATE INDEX idx_vouchers_org_date ON vouchers (organization_id, voucher_date);
CREATE INDEX idx_vouchers_status ON vouchers (status);

CREATE TABLE voucher_items (
    id              BIGSERIAL PRIMARY KEY,
    organization_id BIGINT NOT NULL,
    voucher_id      BIGINT NOT NULL,
    product_id      BIGINT NOT NULL,
    quantity        NUMERIC(14, 2) NOT NULL,
    unit_price      NUMERIC(14, 2) NOT NULL,
    amount          NUMERIC(14, 2) NOT NULL,
    CONSTRAINT fk_voucher_items_voucher FOREIGN KEY (voucher_id, organization_id) REFERENCES vouchers (id, organization_id) ON DELETE CASCADE,
    CONSTRAINT fk_voucher_items_product FOREIGN KEY (product_id, organization_id) REFERENCES products (id, organization_id),
    CONSTRAINT ck_voucher_items_quantity CHECK (quantity > 0),
    CONSTRAINT ck_voucher_items_unit_price CHECK (unit_price >= 0),
    CONSTRAINT ck_voucher_items_amount CHECK (amount >= 0)
);

CREATE INDEX idx_voucher_items_voucher ON voucher_items (voucher_id, organization_id);
CREATE INDEX idx_voucher_items_product ON voucher_items (product_id, organization_id);

-- Concurrency-safe voucher numbering: the service atomically locks the row
-- (SELECT ... FOR UPDATE), increments last_value, and formats the number as
-- <PREFIX>-<last_value>. Combined with the unique (organization_id,
-- voucher_number) constraint as a backstop with conflict retry.
CREATE TABLE document_sequences (
    organization_id BIGINT NOT NULL,
    document_type   VARCHAR(30) NOT NULL,
    last_value      BIGINT NOT NULL DEFAULT 0,
    updated_at      TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_document_sequences PRIMARY KEY (organization_id, document_type),
    CONSTRAINT fk_document_sequences_organization FOREIGN KEY (organization_id) REFERENCES organization (id)
);

-- Tie inventory movement to the voucher that caused it so stock history is
-- auditable and posted vouchers cannot be hard-deleted.
ALTER TABLE inventory_transactions
    ADD COLUMN voucher_id BIGINT,
    ADD CONSTRAINT fk_inventory_tx_voucher FOREIGN KEY (voucher_id, organization_id) REFERENCES vouchers (id, organization_id);

CREATE INDEX idx_inventory_tx_voucher ON inventory_transactions (voucher_id, organization_id);
