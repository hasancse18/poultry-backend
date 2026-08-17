-- V11: Organization type (business model support)
--
-- POULTRY_COMPANY  = a poultry company that controls its dealers (default for
--                    existing organizations, preserving current behavior).
-- DEALER           = an independent dealer that is itself a SaaS tenant and may
--                    own exactly one primary Dealer profile (enforced in the
--                    service layer; a DB partial unique index cannot reference
--                    organization.type from another table).

ALTER TABLE organization ADD COLUMN type VARCHAR(30) NOT NULL DEFAULT 'POULTRY_COMPANY';

ALTER TABLE organization ADD CONSTRAINT ck_organization_type
    CHECK (type IN ('POULTRY_COMPANY', 'DEALER'));
