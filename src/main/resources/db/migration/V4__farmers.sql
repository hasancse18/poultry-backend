-- V4: Farmers
-- A farmer belongs to one dealer; the composite FK guarantees the farmer and
-- its dealer belong to the SAME organization (tenant isolation at DB level).

CREATE TABLE farmers (
    id              BIGSERIAL PRIMARY KEY,
    organization_id BIGINT NOT NULL,
    dealer_id       BIGINT NOT NULL,
    name            VARCHAR(150) NOT NULL,
    phone           VARCHAR(50),
    address         TEXT,
    village         VARCHAR(150),
    nid             VARCHAR(50),
    status          VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at      TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by      VARCHAR(100),
    updated_by      VARCHAR(100),
    CONSTRAINT fk_farmers_organization FOREIGN KEY (organization_id) REFERENCES organization (id),
    CONSTRAINT fk_farmers_dealer FOREIGN KEY (dealer_id, organization_id) REFERENCES dealers (id, organization_id),
    CONSTRAINT uk_farmers_organization_nid UNIQUE (organization_id, nid),
    CONSTRAINT uk_farmers_id_organization UNIQUE (id, organization_id),
    CONSTRAINT ck_farmers_status CHECK (status IN ('ACTIVE', 'INACTIVE'))
);

CREATE INDEX idx_farmers_organization ON farmers (organization_id);
CREATE INDEX idx_farmers_dealer ON farmers (dealer_id, organization_id);
CREATE INDEX idx_farmers_name ON farmers (name);
CREATE INDEX idx_farmers_status ON farmers (status);

-- DEALER and FARMER user accounts: link a user to the dealer/farmer record
-- they are scoped to. A user may be linked to at most one of them, and the
-- composite FKs guarantee the linked record belongs to the user's organization.
ALTER TABLE users
    ADD COLUMN dealer_id BIGINT,
    ADD COLUMN farmer_id BIGINT,
    ADD CONSTRAINT fk_users_dealer FOREIGN KEY (dealer_id, organization_id) REFERENCES dealers (id, organization_id),
    ADD CONSTRAINT fk_users_farmer FOREIGN KEY (farmer_id, organization_id) REFERENCES farmers (id, organization_id),
    ADD CONSTRAINT ck_users_dealer_farmer CHECK (
        (dealer_id IS NOT NULL AND organization_id IS NOT NULL AND farmer_id IS NULL)
        OR (farmer_id IS NOT NULL AND organization_id IS NOT NULL AND dealer_id IS NULL)
        OR (dealer_id IS NULL AND farmer_id IS NULL)
    );

CREATE INDEX idx_users_dealer ON users (dealer_id, organization_id);
CREATE INDEX idx_users_farmer ON users (farmer_id, organization_id);
