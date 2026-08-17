-- V14: Phase 5B - poultry sale lots, brokers, broker sales/ledger/payments,
-- return requests, and the farmer ledger references for poultry deliveries and
-- returns.
--
-- Poultry is tracked as traceable sale lots (never converted into anonymous
-- inventory stock). A lot records the farmer->dealer/external sale and is
-- consumed exactly once by a dealer->broker sale (unique sale_lot_id). Broker
-- accounting mirrors the farmer ledger: outstanding is always computed as
-- SUM(DEBIT) - SUM(CREDIT), never stored. Posted financial transactions
-- (broker sales, broker payments, farmer deliveries, completed returns) are
-- never hard-deleted; typed FKs RESTRICT deletion.

-- 1) Sale lots - one row per farmer poultry sale (serial record).
CREATE TABLE sale_lots (
    id               BIGSERIAL PRIMARY KEY,
    organization_id  BIGINT NOT NULL,
    batch_id         BIGINT NOT NULL,
    farmer_id        BIGINT NOT NULL,
    dealer_id        BIGINT NOT NULL,
    serial_number    VARCHAR(50) NOT NULL,
    pieces           NUMERIC(14, 2) NOT NULL,
    weight           NUMERIC(14, 2) NOT NULL,
    unit_price       NUMERIC(14, 2) NOT NULL DEFAULT 0,
    total_amount     NUMERIC(14, 2) NOT NULL,
    sale_date        DATE NOT NULL,
    buyer_type       VARCHAR(20) NOT NULL,
    buyer_name       VARCHAR(150),
    buyer_phone      VARCHAR(50),
    status           VARCHAR(20) NOT NULL DEFAULT 'AVAILABLE',
    notes            TEXT,
    created_at       TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at       TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by       VARCHAR(100),
    updated_by       VARCHAR(100),
    CONSTRAINT fk_sale_lots_organization FOREIGN KEY (organization_id) REFERENCES organization (id),
    CONSTRAINT fk_sale_lots_batch FOREIGN KEY (batch_id, organization_id) REFERENCES farmer_batches (id, organization_id),
    CONSTRAINT fk_sale_lots_farmer FOREIGN KEY (farmer_id, organization_id) REFERENCES farmers (id, organization_id),
    CONSTRAINT fk_sale_lots_dealer FOREIGN KEY (dealer_id, organization_id) REFERENCES dealers (id, organization_id),
    CONSTRAINT uk_sale_lots_org_batch_serial UNIQUE (organization_id, batch_id, serial_number),
    CONSTRAINT uk_sale_lots_id_organization UNIQUE (id, organization_id),
    CONSTRAINT ck_sale_lots_buyer_type CHECK (buyer_type IN ('DEALER', 'EXTERNAL')),
    CONSTRAINT ck_sale_lots_status CHECK (status IN ('AVAILABLE', 'SOLD', 'EXTERNAL')),
    CONSTRAINT ck_sale_lots_pieces CHECK (pieces > 0),
    CONSTRAINT ck_sale_lots_weight CHECK (weight > 0),
    CONSTRAINT ck_sale_lots_unit_price CHECK (unit_price >= 0),
    CONSTRAINT ck_sale_lots_total CHECK (total_amount >= 0)
);

CREATE INDEX idx_sale_lots_organization ON sale_lots (organization_id);
CREATE INDEX idx_sale_lots_batch ON sale_lots (batch_id, organization_id);
CREATE INDEX idx_sale_lots_farmer ON sale_lots (farmer_id, organization_id);
CREATE INDEX idx_sale_lots_dealer ON sale_lots (dealer_id, organization_id);
CREATE INDEX idx_sale_lots_status ON sale_lots (status);

-- 2) Brokers - belong to the dealer's organization (tenant scoped).
CREATE TABLE brokers (
    id               BIGSERIAL PRIMARY KEY,
    organization_id  BIGINT NOT NULL,
    name             VARCHAR(150) NOT NULL,
    phone            VARCHAR(50),
    address          TEXT,
    status           VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    notes            TEXT,
    created_at       TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at       TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by       VARCHAR(100),
    updated_by       VARCHAR(100),
    CONSTRAINT fk_brokers_organization FOREIGN KEY (organization_id) REFERENCES organization (id),
    CONSTRAINT uk_brokers_id_organization UNIQUE (id, organization_id),
    CONSTRAINT ck_brokers_status CHECK (status IN ('ACTIVE', 'INACTIVE'))
);

CREATE INDEX idx_brokers_organization ON brokers (organization_id);
CREATE INDEX idx_brokers_status ON brokers (status);

-- 3) Broker sales - one row per lot sold by the dealer to a broker. The unique
-- sale_lot_id prevents the same lot being sold twice (even concurrently).
CREATE TABLE broker_sales (
    id               BIGSERIAL PRIMARY KEY,
    organization_id  BIGINT NOT NULL,
    dealer_id        BIGINT NOT NULL,
    broker_id        BIGINT NOT NULL,
    sale_lot_id      BIGINT NOT NULL,
    selling_price    NUMERIC(14, 2) NOT NULL,
    amount           NUMERIC(14, 2) NOT NULL,
    sale_date        DATE NOT NULL,
    created_at       TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at       TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by       VARCHAR(100),
    updated_by       VARCHAR(100),
    CONSTRAINT fk_broker_sales_organization FOREIGN KEY (organization_id) REFERENCES organization (id),
    CONSTRAINT fk_broker_sales_dealer FOREIGN KEY (dealer_id, organization_id) REFERENCES dealers (id, organization_id),
    CONSTRAINT fk_broker_sales_broker FOREIGN KEY (broker_id, organization_id) REFERENCES brokers (id, organization_id),
    CONSTRAINT fk_broker_sales_sale_lot FOREIGN KEY (sale_lot_id, organization_id) REFERENCES sale_lots (id, organization_id),
    CONSTRAINT uk_broker_sales_sale_lot UNIQUE (sale_lot_id),
    CONSTRAINT uk_broker_sales_id_organization UNIQUE (id, organization_id),
    CONSTRAINT ck_broker_sales_selling_price CHECK (selling_price >= 0),
    CONSTRAINT ck_broker_sales_amount CHECK (amount >= 0)
);

CREATE INDEX idx_broker_sales_organization ON broker_sales (organization_id);
CREATE INDEX idx_broker_sales_broker ON broker_sales (broker_id, organization_id);
CREATE INDEX idx_broker_sales_dealer ON broker_sales (dealer_id, organization_id);
CREATE INDEX idx_broker_sales_date ON broker_sales (organization_id, sale_date);

-- 4) Broker payments - mirror the farmer payments idempotency rules.
CREATE TABLE broker_payments (
    id               BIGSERIAL PRIMARY KEY,
    organization_id  BIGINT NOT NULL,
    dealer_id        BIGINT NOT NULL,
    broker_id        BIGINT NOT NULL,
    amount           NUMERIC(14, 2) NOT NULL,
    payment_method   VARCHAR(30) NOT NULL,
    reference_number VARCHAR(100),
    payment_date     DATE NOT NULL,
    notes            TEXT,
    created_at       TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at       TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by       VARCHAR(100),
    updated_by       VARCHAR(100),
    CONSTRAINT fk_broker_payments_organization FOREIGN KEY (organization_id) REFERENCES organization (id),
    CONSTRAINT fk_broker_payments_dealer FOREIGN KEY (dealer_id, organization_id) REFERENCES dealers (id, organization_id),
    CONSTRAINT fk_broker_payments_broker FOREIGN KEY (broker_id, organization_id) REFERENCES brokers (id, organization_id),
    CONSTRAINT uk_broker_payments_organization_reference UNIQUE (organization_id, reference_number),
    CONSTRAINT uk_broker_payments_id_organization UNIQUE (id, organization_id),
    CONSTRAINT ck_broker_payments_method CHECK (payment_method IN ('CASH', 'BANK', 'MOBILE_BANKING')),
    CONSTRAINT ck_broker_payments_amount CHECK (amount > 0),
    CONSTRAINT ck_broker_payments_reference CHECK (payment_method = 'CASH' OR reference_number IS NOT NULL)
);

CREATE INDEX idx_broker_payments_organization ON broker_payments (organization_id);
CREATE INDEX idx_broker_payments_broker ON broker_payments (broker_id, organization_id);
CREATE INDEX idx_broker_payments_date ON broker_payments (organization_id, payment_date);

-- 5) Broker ledger entries - typed references; outstanding is computed.
CREATE TABLE broker_ledger_entries (
    id               BIGSERIAL PRIMARY KEY,
    organization_id  BIGINT NOT NULL,
    broker_id        BIGINT NOT NULL,
    entry_type       VARCHAR(20) NOT NULL,
    amount           NUMERIC(14, 2) NOT NULL,
    transaction_date DATE NOT NULL,
    description      VARCHAR(500),
    sale_id          BIGINT,
    payment_id       BIGINT,
    created_at       TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at       TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by       VARCHAR(100),
    updated_by       VARCHAR(100),
    CONSTRAINT fk_broker_ledger_organization FOREIGN KEY (organization_id) REFERENCES organization (id),
    CONSTRAINT fk_broker_ledger_broker FOREIGN KEY (broker_id, organization_id) REFERENCES brokers (id, organization_id),
    CONSTRAINT fk_broker_ledger_sale FOREIGN KEY (sale_id, organization_id) REFERENCES broker_sales (id, organization_id),
    CONSTRAINT fk_broker_ledger_payment FOREIGN KEY (payment_id, organization_id) REFERENCES broker_payments (id, organization_id),
    CONSTRAINT ck_broker_ledger_entry_type CHECK (entry_type IN ('DEBIT', 'CREDIT')),
    CONSTRAINT ck_broker_ledger_amount CHECK (amount > 0),
    CONSTRAINT ck_broker_ledger_reference CHECK (
        (entry_type = 'DEBIT' AND sale_id IS NOT NULL AND payment_id IS NULL)
        OR (entry_type = 'CREDIT' AND payment_id IS NOT NULL AND sale_id IS NULL)
    ),
    CONSTRAINT uk_broker_ledger_sale UNIQUE (sale_id),
    CONSTRAINT uk_broker_ledger_payment UNIQUE (payment_id)
);

CREATE INDEX idx_broker_ledger_organization ON broker_ledger_entries (organization_id);
CREATE INDEX idx_broker_ledger_broker ON broker_ledger_entries (broker_id, organization_id);
CREATE INDEX idx_broker_ledger_date ON broker_ledger_entries (organization_id, transaction_date);

-- 6) Return requests - farmer returns unused inputs; dealer approves, completes.
CREATE TABLE return_requests (
    id               BIGSERIAL PRIMARY KEY,
    organization_id  BIGINT NOT NULL,
    farmer_id        BIGINT NOT NULL,
    dealer_id        BIGINT NOT NULL,
    return_number    VARCHAR(50) NOT NULL,
    status           VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    return_date      DATE NOT NULL,
    notes            TEXT,
    created_at       TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at       TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by       VARCHAR(100),
    updated_by       VARCHAR(100),
    CONSTRAINT fk_return_requests_organization FOREIGN KEY (organization_id) REFERENCES organization (id),
    CONSTRAINT fk_return_requests_farmer FOREIGN KEY (farmer_id, organization_id) REFERENCES farmers (id, organization_id),
    CONSTRAINT fk_return_requests_dealer FOREIGN KEY (dealer_id, organization_id) REFERENCES dealers (id, organization_id),
    CONSTRAINT uk_return_requests_organization_number UNIQUE (organization_id, return_number),
    CONSTRAINT uk_return_requests_id_organization UNIQUE (id, organization_id),
    CONSTRAINT ck_return_requests_status CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED', 'COMPLETED', 'CANCELLED'))
);

CREATE INDEX idx_return_requests_organization ON return_requests (organization_id);
CREATE INDEX idx_return_requests_farmer ON return_requests (farmer_id, organization_id);
CREATE INDEX idx_return_requests_dealer ON return_requests (dealer_id, organization_id);
CREATE INDEX idx_return_requests_status ON return_requests (status);

-- 7) Return request items - money fields mirror voucher_items.
CREATE TABLE return_request_items (
    id                BIGSERIAL PRIMARY KEY,
    organization_id   BIGINT NOT NULL,
    return_request_id BIGINT NOT NULL,
    product_id        BIGINT NOT NULL,
    quantity          NUMERIC(14, 2) NOT NULL,
    unit_price        NUMERIC(14, 2) NOT NULL,
    amount            NUMERIC(14, 2) NOT NULL,
    reason            VARCHAR(500),
    created_at        TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at        TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by        VARCHAR(100),
    updated_by        VARCHAR(100),
    CONSTRAINT fk_return_items_organization FOREIGN KEY (organization_id) REFERENCES organization (id),
    CONSTRAINT fk_return_items_request FOREIGN KEY (return_request_id, organization_id) REFERENCES return_requests (id, organization_id) ON DELETE CASCADE,
    CONSTRAINT fk_return_items_product FOREIGN KEY (product_id, organization_id) REFERENCES products (id, organization_id),
    CONSTRAINT ck_return_items_quantity CHECK (quantity > 0),
    CONSTRAINT ck_return_items_unit_price CHECK (unit_price >= 0),
    CONSTRAINT ck_return_items_amount CHECK (amount >= 0)
);

CREATE INDEX idx_return_items_request ON return_request_items (return_request_id, organization_id);
CREATE INDEX idx_return_items_product ON return_request_items (product_id, organization_id);

-- 8) Farmer ledger extension: poultry deliveries (farmer -> dealer) and
-- completed returns both credit the farmer. The reference CHECK is relaxed to
-- allow a CREDIT to reference exactly one of payment / sale lot / return.
ALTER TABLE ledger_entries ADD COLUMN sale_lot_id BIGINT;
ALTER TABLE ledger_entries ADD COLUMN return_request_id BIGINT;

ALTER TABLE ledger_entries DROP CONSTRAINT ck_ledger_reference;
ALTER TABLE ledger_entries ADD CONSTRAINT ck_ledger_reference CHECK (
    (entry_type = 'DEBIT' AND voucher_id IS NOT NULL AND payment_id IS NULL AND sale_lot_id IS NULL AND return_request_id IS NULL)
    OR (entry_type = 'CREDIT' AND payment_id IS NOT NULL AND voucher_id IS NULL AND sale_lot_id IS NULL AND return_request_id IS NULL)
    OR (entry_type = 'CREDIT' AND sale_lot_id IS NOT NULL AND voucher_id IS NULL AND payment_id IS NULL AND return_request_id IS NULL)
    OR (entry_type = 'CREDIT' AND return_request_id IS NOT NULL AND voucher_id IS NULL AND payment_id IS NULL AND sale_lot_id IS NULL)
);

ALTER TABLE ledger_entries ADD CONSTRAINT fk_ledger_sale_lot FOREIGN KEY (sale_lot_id, organization_id) REFERENCES sale_lots (id, organization_id);
ALTER TABLE ledger_entries ADD CONSTRAINT fk_ledger_return FOREIGN KEY (return_request_id, organization_id) REFERENCES return_requests (id, organization_id);
ALTER TABLE ledger_entries ADD CONSTRAINT uk_ledger_sale_lot UNIQUE (sale_lot_id);
ALTER TABLE ledger_entries ADD CONSTRAINT uk_ledger_return UNIQUE (return_request_id);
