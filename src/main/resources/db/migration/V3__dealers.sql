-- V3: Dealers

CREATE TABLE dealers (
    id              BIGSERIAL PRIMARY KEY,
    organization_id BIGINT NOT NULL,
    name            VARCHAR(150) NOT NULL,
    phone           VARCHAR(50),
    address         TEXT,
    nid             VARCHAR(50),
    shop_name       VARCHAR(150),
    credit_limit    NUMERIC(14, 2) NOT NULL DEFAULT 0,
    status          VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at      TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by      VARCHAR(100),
    updated_by      VARCHAR(100),
    CONSTRAINT fk_dealers_organization FOREIGN KEY (organization_id) REFERENCES organization (id),
    CONSTRAINT uk_dealers_organization_nid UNIQUE (organization_id, nid),
    CONSTRAINT uk_dealers_id_organization UNIQUE (id, organization_id),
    CONSTRAINT ck_dealers_credit_limit CHECK (credit_limit >= 0),
    CONSTRAINT ck_dealers_status CHECK (status IN ('ACTIVE', 'INACTIVE'))
);

CREATE INDEX idx_dealers_organization ON dealers (organization_id);
CREATE INDEX idx_dealers_name ON dealers (name);
CREATE INDEX idx_dealers_status ON dealers (status);
