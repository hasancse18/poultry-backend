-- V1: Organization

CREATE TABLE organization (
    id            BIGSERIAL PRIMARY KEY,
    name          VARCHAR(150) NOT NULL,
    code          VARCHAR(50)  NOT NULL,
    contact_name  VARCHAR(150),
    contact_email VARCHAR(150),
    contact_phone VARCHAR(50),
    address       TEXT,
    status        VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at    TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at    TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by    VARCHAR(100),
    updated_by    VARCHAR(100),
    CONSTRAINT uk_organization_code UNIQUE (code),
    CONSTRAINT ck_organization_status CHECK (status IN ('ACTIVE', 'INACTIVE'))
);

CREATE INDEX idx_organization_name ON organization (name);
