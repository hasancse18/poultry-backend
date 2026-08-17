-- V13: Add audit columns to voucher_items
--
-- The VoucherItem entity extends the auditable base, but V7 created
-- voucher_items without the audit columns. The vouchers table already has
-- them; this brings voucher_items in line so schema validation passes.

ALTER TABLE voucher_items
    ADD COLUMN created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    ADD COLUMN updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    ADD COLUMN created_by VARCHAR(100),
    ADD COLUMN updated_by VARCHAR(100);
