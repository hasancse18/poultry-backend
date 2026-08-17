-- V12: Phase 5A - farmer poultry batches and daily batch records
--
-- A batch belongs to exactly one farmer; the composite FKs guarantee the
-- farmer and its dealer belong to the SAME organization (tenant isolation at
-- DB level). current_quantity is maintained by the service as
-- initial_quantity - total mortality; the CHECK constraints are the backstop.
-- One daily record per batch per date is enforced by the unique constraint.

CREATE TABLE farmer_batches (
    id               BIGSERIAL PRIMARY KEY,
    organization_id  BIGINT NOT NULL,
    dealer_id        BIGINT NOT NULL,
    farmer_id        BIGINT NOT NULL,
    batch_number     VARCHAR(50) NOT NULL,
    placement_date   DATE NOT NULL,
    initial_quantity NUMERIC(14, 2) NOT NULL,
    current_quantity NUMERIC(14, 2) NOT NULL,
    status           VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    notes            TEXT,
    created_at       TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at       TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by       VARCHAR(100),
    updated_by       VARCHAR(100),
    CONSTRAINT fk_batches_organization FOREIGN KEY (organization_id) REFERENCES organization (id),
    CONSTRAINT fk_batches_dealer FOREIGN KEY (dealer_id, organization_id) REFERENCES dealers (id, organization_id),
    CONSTRAINT fk_batches_farmer FOREIGN KEY (farmer_id, organization_id) REFERENCES farmers (id, organization_id),
    CONSTRAINT uk_batches_organization_number UNIQUE (organization_id, batch_number),
    CONSTRAINT uk_batches_id_organization UNIQUE (id, organization_id),
    CONSTRAINT ck_batches_status CHECK (status IN ('ACTIVE', 'SOLD', 'CLOSED', 'CANCELLED')),
    CONSTRAINT ck_batches_initial_quantity CHECK (initial_quantity > 0),
    CONSTRAINT ck_batches_current_quantity CHECK (current_quantity >= 0),
    CONSTRAINT ck_batches_current_le_initial CHECK (current_quantity <= initial_quantity)
);

CREATE INDEX idx_batches_organization ON farmer_batches (organization_id);
CREATE INDEX idx_batches_farmer ON farmer_batches (farmer_id, organization_id);
CREATE INDEX idx_batches_dealer ON farmer_batches (dealer_id, organization_id);
CREATE INDEX idx_batches_status ON farmer_batches (status);

CREATE TABLE daily_batch_records (
    id              BIGSERIAL PRIMARY KEY,
    organization_id BIGINT NOT NULL,
    batch_id        BIGINT NOT NULL,
    record_date     DATE NOT NULL,
    mortality       NUMERIC(14, 2) NOT NULL DEFAULT 0,
    feed_required   NUMERIC(14, 2) NOT NULL DEFAULT 0,
    feed_consumed   NUMERIC(14, 2) NOT NULL DEFAULT 0,
    medicine_usage  NUMERIC(14, 2) NOT NULL DEFAULT 0,
    vaccine_usage   NUMERIC(14, 2) NOT NULL DEFAULT 0,
    average_weight  NUMERIC(14, 2),
    notes           TEXT,
    created_at      TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by      VARCHAR(100),
    updated_by      VARCHAR(100),
    CONSTRAINT fk_daily_records_organization FOREIGN KEY (organization_id) REFERENCES organization (id),
    CONSTRAINT fk_daily_records_batch FOREIGN KEY (batch_id, organization_id) REFERENCES farmer_batches (id, organization_id),
    CONSTRAINT uk_daily_records_batch_date UNIQUE (batch_id, record_date),
    CONSTRAINT ck_daily_records_mortality CHECK (mortality >= 0),
    CONSTRAINT ck_daily_records_feed_required CHECK (feed_required >= 0),
    CONSTRAINT ck_daily_records_feed_consumed CHECK (feed_consumed >= 0),
    CONSTRAINT ck_daily_records_medicine CHECK (medicine_usage >= 0),
    CONSTRAINT ck_daily_records_vaccine CHECK (vaccine_usage >= 0)
);

CREATE INDEX idx_daily_records_organization ON daily_batch_records (organization_id);
CREATE INDEX idx_daily_records_batch ON daily_batch_records (batch_id, organization_id);
CREATE INDEX idx_daily_records_date ON daily_batch_records (batch_id, record_date);
