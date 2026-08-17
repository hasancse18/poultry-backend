-- V15: Phase 6 - Production hardening & financial integrity
--
-- Financial documents (vouchers, payments) are immutable once posted. Errors
-- are corrected by REVERSAL: a new compensating document is created and linked
-- to the original via reversal_of_id; the original is marked REVERSED. The
-- transaction_reversals table records the reversal relationship, reason, acting
-- user and timestamp for audit and prevents double reversal (one reversal per
-- original document). Idempotency keys let clients retry safely without
-- duplicating documents.
--
-- Compensation semantics:
--   * A posted voucher debits the farmer and reduces dealer stock. Its reversal
--     voucher (also POSTED) credits the farmer's ledger (CREDIT tied to the
--     reversal voucher) and restores dealer stock via REVERSAL inventory
--     transactions. Original voucher stays in history marked REVERSED.
--   * A posted payment credits the farmer. Its reversal payment posts a ledger
--     DEBIT tied to the reversal payment. Outstanding returns to its prior
--     value. Nothing is ever hard-deleted.

-- 1) Vouchers: reversal columns, REVERSED status, self FK, idempotency key.
ALTER TABLE vouchers
    ADD COLUMN reversal_of_id BIGINT,
    ADD COLUMN reversal_reason VARCHAR(500),
    ADD COLUMN reversed_at TIMESTAMP WITH TIME ZONE,
    ADD COLUMN reversed_by VARCHAR(100),
    ADD COLUMN idempotency_key VARCHAR(100);

ALTER TABLE vouchers
    ADD CONSTRAINT fk_vouchers_reversal_of
        FOREIGN KEY (reversal_of_id, organization_id) REFERENCES vouchers (id, organization_id);

ALTER TABLE vouchers DROP CONSTRAINT ck_vouchers_status;
ALTER TABLE vouchers ADD CONSTRAINT ck_vouchers_status
    CHECK (status IN ('DRAFT', 'CONFIRMED', 'POSTED', 'REVERSED', 'CANCELLED'));

CREATE UNIQUE INDEX uk_vouchers_org_idempotency
    ON vouchers (organization_id, idempotency_key)
    WHERE idempotency_key IS NOT NULL;

CREATE INDEX idx_vouchers_reversal_of ON vouchers (reversal_of_id, organization_id);

-- 2) Payments: status + reversal columns + self FK + idempotency key.
ALTER TABLE payments
    ADD COLUMN status VARCHAR(20) NOT NULL DEFAULT 'POSTED',
    ADD COLUMN reversal_of_id BIGINT,
    ADD COLUMN reversal_reason VARCHAR(500),
    ADD COLUMN reversed_at TIMESTAMP WITH TIME ZONE,
    ADD COLUMN reversed_by VARCHAR(100),
    ADD COLUMN idempotency_key VARCHAR(100),
    ADD COLUMN version BIGINT NOT NULL DEFAULT 0;

ALTER TABLE payments
    ADD CONSTRAINT ck_payments_status CHECK (status IN ('POSTED', 'REVERSED'));

ALTER TABLE payments
    ADD CONSTRAINT fk_payments_reversal_of
        FOREIGN KEY (reversal_of_id, organization_id) REFERENCES payments (id, organization_id);

-- Reversal payments do not need a reference number (a reference belongs to the
-- original payment and must not be reused).
ALTER TABLE payments DROP CONSTRAINT ck_payments_reference;
ALTER TABLE payments ADD CONSTRAINT ck_payments_reference CHECK (
    payment_method = 'CASH' OR reference_number IS NOT NULL OR reversal_of_id IS NOT NULL
);

CREATE UNIQUE INDEX uk_payments_org_idempotency
    ON payments (organization_id, idempotency_key)
    WHERE idempotency_key IS NOT NULL;

CREATE INDEX idx_payments_reversal_of ON payments (reversal_of_id, organization_id);

-- 3) Ledger: allow compensating entries tied to reversal documents.
--    A reversal voucher posts a CREDIT; a reversal payment posts a DEBIT.
ALTER TABLE ledger_entries DROP CONSTRAINT ck_ledger_reference;
ALTER TABLE ledger_entries ADD CONSTRAINT ck_ledger_reference CHECK (
    (entry_type = 'DEBIT' AND voucher_id IS NOT NULL AND payment_id IS NULL AND sale_lot_id IS NULL AND return_request_id IS NULL)
    OR (entry_type = 'CREDIT' AND payment_id IS NOT NULL AND voucher_id IS NULL AND sale_lot_id IS NULL AND return_request_id IS NULL)
    OR (entry_type = 'CREDIT' AND sale_lot_id IS NOT NULL AND voucher_id IS NULL AND payment_id IS NULL AND return_request_id IS NULL)
    OR (entry_type = 'CREDIT' AND return_request_id IS NOT NULL AND voucher_id IS NULL AND payment_id IS NULL AND sale_lot_id IS NULL)
    OR (entry_type = 'CREDIT' AND voucher_id IS NOT NULL AND payment_id IS NULL AND sale_lot_id IS NULL AND return_request_id IS NULL)
    OR (entry_type = 'DEBIT' AND payment_id IS NOT NULL AND voucher_id IS NULL AND sale_lot_id IS NULL AND return_request_id IS NULL)
);

-- 4) Inventory: introduce an explicit REVERSAL transaction type so stock
--    corrections are clearly distinguishable in the history.
ALTER TABLE inventory_transactions DROP CONSTRAINT ck_inventory_tx_type;
ALTER TABLE inventory_transactions ADD CONSTRAINT ck_inventory_tx_type CHECK (
    type IN ('PURCHASE', 'TRANSFER_IN', 'TRANSFER_OUT', 'SALE', 'RETURN', 'ADJUSTMENT', 'REVERSAL')
);

-- 5) Audit table: exactly one reversal per original document (prevents double
--    reversal even under concurrency).
CREATE TABLE transaction_reversals (
    id                      BIGSERIAL PRIMARY KEY,
    organization_id         BIGINT NOT NULL,
    document_type           VARCHAR(30) NOT NULL,
    original_document_id    BIGINT NOT NULL,
    reversal_document_id    BIGINT NOT NULL,
    reason                  VARCHAR(500) NOT NULL,
    created_by              VARCHAR(100),
    created_at              TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_reversals_organization FOREIGN KEY (organization_id) REFERENCES organization (id),
    CONSTRAINT ck_reversals_document_type CHECK (document_type IN ('VOUCHER', 'PAYMENT')),
    CONSTRAINT uk_reversals_original UNIQUE (document_type, original_document_id),
    CONSTRAINT uk_reversals_reversal UNIQUE (document_type, reversal_document_id)
);

CREATE INDEX idx_reversals_organization ON transaction_reversals (organization_id);
CREATE INDEX idx_reversals_original ON transaction_reversals (document_type, original_document_id);
