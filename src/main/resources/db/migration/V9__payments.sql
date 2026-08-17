-- V9: Payments
--
-- BANK and MOBILE_BANKING payments MUST carry a reference number so the
-- (organization_id, reference_number) unique constraint provides idempotency.
-- Payments can never be hard-deleted: the ledger CREDIT links back via a
-- typed FK (RESTRICT).

CREATE TABLE payments (
    id               BIGSERIAL PRIMARY KEY,
    organization_id  BIGINT NOT NULL,
    farmer_id        BIGINT NOT NULL,
    dealer_id        BIGINT NOT NULL,
    amount           NUMERIC(14, 2) NOT NULL,
    payment_method   VARCHAR(30) NOT NULL,
    reference_number VARCHAR(100),
    payment_date     DATE NOT NULL,
    notes            TEXT,
    created_at       TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at       TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by       VARCHAR(100),
    updated_by       VARCHAR(100),
    CONSTRAINT fk_payments_organization FOREIGN KEY (organization_id) REFERENCES organization (id),
    CONSTRAINT fk_payments_farmer FOREIGN KEY (farmer_id, organization_id) REFERENCES farmers (id, organization_id),
    CONSTRAINT fk_payments_dealer FOREIGN KEY (dealer_id, organization_id) REFERENCES dealers (id, organization_id),
    CONSTRAINT uk_payments_organization_reference UNIQUE (organization_id, reference_number),
    CONSTRAINT uk_payments_id_organization UNIQUE (id, organization_id),
    CONSTRAINT ck_payments_method CHECK (payment_method IN ('CASH', 'BANK', 'MOBILE_BANKING')),
    CONSTRAINT ck_payments_amount CHECK (amount > 0),
    CONSTRAINT ck_payments_reference CHECK (payment_method = 'CASH' OR reference_number IS NOT NULL)
);

CREATE INDEX idx_payments_organization ON payments (organization_id);
CREATE INDEX idx_payments_farmer ON payments (farmer_id, organization_id);
CREATE INDEX idx_payments_dealer ON payments (dealer_id, organization_id);
CREATE INDEX idx_payments_org_date ON payments (organization_id, payment_date);

-- Tie the ledger CREDIT to the payment so payments cannot be hard-deleted.
ALTER TABLE ledger_entries
    ADD CONSTRAINT fk_ledger_payment FOREIGN KEY (payment_id, organization_id) REFERENCES payments (id, organization_id);
