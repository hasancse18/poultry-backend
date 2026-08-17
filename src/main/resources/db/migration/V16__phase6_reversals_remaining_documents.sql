-- V16: Phase 6 - reversal/correction for the remaining posted financial
-- documents: farmer sale lots, completed returns, broker sales and broker
-- payments. The same immutable + compensating-document pattern established for
-- vouchers and payments in V15 applies:
--   * the original document is never edited or deleted; it is marked REVERSED
--     with reason / acting user / timestamp;
--   * a NEW compensating document is created and linked via reversal_of_id;
--   * the transaction_reversals audit table records the relationship and
--     prevents double reversal (unique on (document_type, original_document_id));
--   * every original effect is reversed - sale lot: batch quantity and farmer
--     ledger; return: dealer inventory and farmer ledger; broker sale: lot
--     availability and broker ledger; broker payment: broker ledger.

-- 1) Extend the reversal audit table to the new document types.
ALTER TABLE transaction_reversals DROP CONSTRAINT ck_reversals_document_type;
ALTER TABLE transaction_reversals ADD CONSTRAINT ck_reversals_document_type CHECK (
    document_type IN ('VOUCHER', 'PAYMENT', 'SALE_LOT', 'RETURN', 'BROKER_SALE', 'BROKER_PAYMENT')
);

-- 2) Sale lots: REVERSED status + reversal columns + self FK.
ALTER TABLE sale_lots
    ADD COLUMN reversal_of_id BIGINT,
    ADD COLUMN reversal_reason VARCHAR(500),
    ADD COLUMN reversed_at TIMESTAMP WITH TIME ZONE,
    ADD COLUMN reversed_by VARCHAR(100);

ALTER TABLE sale_lots DROP CONSTRAINT ck_sale_lots_status;
ALTER TABLE sale_lots ADD CONSTRAINT ck_sale_lots_status
    CHECK (status IN ('AVAILABLE', 'SOLD', 'EXTERNAL', 'REVERSED'));

ALTER TABLE sale_lots
    ADD CONSTRAINT fk_sale_lots_reversal_of
        FOREIGN KEY (reversal_of_id, organization_id) REFERENCES sale_lots (id, organization_id);

CREATE INDEX idx_sale_lots_reversal_of ON sale_lots (reversal_of_id, organization_id);

-- 3) Return requests: REVERSED status + reversal columns + self FK.
ALTER TABLE return_requests
    ADD COLUMN reversal_of_id BIGINT,
    ADD COLUMN reversal_reason VARCHAR(500),
    ADD COLUMN reversed_at TIMESTAMP WITH TIME ZONE,
    ADD COLUMN reversed_by VARCHAR(100);

ALTER TABLE return_requests DROP CONSTRAINT ck_return_requests_status;
ALTER TABLE return_requests ADD CONSTRAINT ck_return_requests_status
    CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED', 'COMPLETED', 'CANCELLED', 'REVERSED'));

ALTER TABLE return_requests
    ADD CONSTRAINT fk_return_requests_reversal_of
        FOREIGN KEY (reversal_of_id, organization_id) REFERENCES return_requests (id, organization_id);

CREATE INDEX idx_return_requests_reversal_of ON return_requests (reversal_of_id, organization_id);

-- 4) Broker sales: reversal columns + self FK. A lot is consumed by exactly one
--    ACTIVE broker sale, so the uniqueness moves from a plain UNIQUE to a
--    partial index that excludes reversal rows and reversed originals (a lot
--    whose sale was reversed becomes AVAILABLE and may be sold again).
ALTER TABLE broker_sales
    ADD COLUMN reversal_of_id BIGINT,
    ADD COLUMN reversal_reason VARCHAR(500),
    ADD COLUMN reversed_at TIMESTAMP WITH TIME ZONE,
    ADD COLUMN reversed_by VARCHAR(100);

ALTER TABLE broker_sales
    ADD CONSTRAINT fk_broker_sales_reversal_of
        FOREIGN KEY (reversal_of_id, organization_id) REFERENCES broker_sales (id, organization_id);

ALTER TABLE broker_sales DROP CONSTRAINT uk_broker_sales_sale_lot;
CREATE UNIQUE INDEX uk_broker_sales_sale_lot_active
    ON broker_sales (sale_lot_id) WHERE reversal_of_id IS NULL AND reversed_at IS NULL;

CREATE INDEX idx_broker_sales_reversal_of ON broker_sales (reversal_of_id, organization_id);

-- 5) Broker payments: status + reversal columns + self FK. A reversal payment
--    does not carry a reference number (the original's reference is never
--    reused).
ALTER TABLE broker_payments
    ADD COLUMN status VARCHAR(20) NOT NULL DEFAULT 'POSTED',
    ADD COLUMN reversal_of_id BIGINT,
    ADD COLUMN reversal_reason VARCHAR(500),
    ADD COLUMN reversed_at TIMESTAMP WITH TIME ZONE,
    ADD COLUMN reversed_by VARCHAR(100);

ALTER TABLE broker_payments
    ADD CONSTRAINT ck_broker_payments_status CHECK (status IN ('POSTED', 'REVERSED'));

ALTER TABLE broker_payments DROP CONSTRAINT ck_broker_payments_reference;
ALTER TABLE broker_payments ADD CONSTRAINT ck_broker_payments_reference CHECK (
    payment_method = 'CASH' OR reference_number IS NOT NULL OR reversal_of_id IS NOT NULL
);

ALTER TABLE broker_payments
    ADD CONSTRAINT fk_broker_payments_reversal_of
        FOREIGN KEY (reversal_of_id, organization_id) REFERENCES broker_payments (id, organization_id);

CREATE INDEX idx_broker_payments_reversal_of ON broker_payments (reversal_of_id, organization_id);

-- 6) Farmer ledger: allow the compensating DEBIT tied to a reversal sale lot
--    and the compensating DEBIT tied to a reversal return. Every other rule
--    (one document type per entry, original postings stay DEBIT/CREDIT as
--    before) is unchanged.
ALTER TABLE ledger_entries DROP CONSTRAINT ck_ledger_reference;
ALTER TABLE ledger_entries ADD CONSTRAINT ck_ledger_reference CHECK (
    (entry_type = 'DEBIT' AND voucher_id IS NOT NULL AND payment_id IS NULL AND sale_lot_id IS NULL AND return_request_id IS NULL)
    OR (entry_type = 'CREDIT' AND payment_id IS NOT NULL AND voucher_id IS NULL AND sale_lot_id IS NULL AND return_request_id IS NULL)
    OR (entry_type = 'CREDIT' AND sale_lot_id IS NOT NULL AND voucher_id IS NULL AND payment_id IS NULL AND return_request_id IS NULL)
    OR (entry_type = 'CREDIT' AND return_request_id IS NOT NULL AND voucher_id IS NULL AND payment_id IS NULL AND sale_lot_id IS NULL)
    OR (entry_type = 'CREDIT' AND voucher_id IS NOT NULL AND payment_id IS NULL AND sale_lot_id IS NULL AND return_request_id IS NULL)
    OR (entry_type = 'DEBIT' AND payment_id IS NOT NULL AND voucher_id IS NULL AND sale_lot_id IS NULL AND return_request_id IS NULL)
    OR (entry_type = 'DEBIT' AND sale_lot_id IS NOT NULL AND voucher_id IS NULL AND payment_id IS NULL AND return_request_id IS NULL)
    OR (entry_type = 'DEBIT' AND return_request_id IS NOT NULL AND voucher_id IS NULL AND payment_id IS NULL AND sale_lot_id IS NULL)
);

-- 7) Broker ledger: allow the compensating entries - a CREDIT tied to a
--    (reversal) sale and a DEBIT tied to a (reversal) payment.
ALTER TABLE broker_ledger_entries DROP CONSTRAINT ck_broker_ledger_reference;
ALTER TABLE broker_ledger_entries ADD CONSTRAINT ck_broker_ledger_reference CHECK (
    (entry_type = 'DEBIT' AND sale_id IS NOT NULL AND payment_id IS NULL)
    OR (entry_type = 'CREDIT' AND payment_id IS NOT NULL AND sale_id IS NULL)
    OR (entry_type = 'CREDIT' AND sale_id IS NOT NULL AND payment_id IS NULL)
    OR (entry_type = 'DEBIT' AND payment_id IS NOT NULL AND sale_id IS NULL)
);
