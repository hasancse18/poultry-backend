-- V8: Farmer ledger entries
--
-- Ledger entries use TYPED references (voucher_id / payment_id) instead of a
-- generic reference_type/reference_id pair. This gives real referential
-- integrity: a POSTED voucher cannot be deleted while its DEBIT exists, and a
-- payment cannot be deleted while its CREDIT exists. Outstanding is computed
-- as SUM(DEBIT) - SUM(CREDIT); it is never stored, so it cannot drift.
-- The payment_id FK is added in V9 after the payments table exists.

CREATE TABLE ledger_entries (
    id               BIGSERIAL PRIMARY KEY,
    organization_id  BIGINT NOT NULL,
    farmer_id        BIGINT NOT NULL,
    entry_type       VARCHAR(20) NOT NULL,
    amount           NUMERIC(14, 2) NOT NULL,
    transaction_date DATE NOT NULL,
    description      VARCHAR(500),
    voucher_id       BIGINT,
    payment_id       BIGINT,
    created_at       TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at       TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by       VARCHAR(100),
    updated_by       VARCHAR(100),
    CONSTRAINT fk_ledger_organization FOREIGN KEY (organization_id) REFERENCES organization (id),
    CONSTRAINT fk_ledger_farmer FOREIGN KEY (farmer_id, organization_id) REFERENCES farmers (id, organization_id),
    CONSTRAINT fk_ledger_voucher FOREIGN KEY (voucher_id, organization_id) REFERENCES vouchers (id, organization_id),
    CONSTRAINT ck_ledger_entry_type CHECK (entry_type IN ('DEBIT', 'CREDIT')),
    CONSTRAINT ck_ledger_amount CHECK (amount > 0),
    CONSTRAINT ck_ledger_reference CHECK (
        (entry_type = 'DEBIT' AND voucher_id IS NOT NULL AND payment_id IS NULL)
        OR (entry_type = 'CREDIT' AND payment_id IS NOT NULL AND voucher_id IS NULL)
    ),
    CONSTRAINT uk_ledger_voucher UNIQUE (voucher_id),
    CONSTRAINT uk_ledger_payment UNIQUE (payment_id)
);

CREATE INDEX idx_ledger_organization ON ledger_entries (organization_id);
CREATE INDEX idx_ledger_farmer ON ledger_entries (farmer_id, organization_id);
CREATE INDEX idx_ledger_farmer_date ON ledger_entries (farmer_id, organization_id, transaction_date);
CREATE INDEX idx_ledger_org_date ON ledger_entries (organization_id, transaction_date);
