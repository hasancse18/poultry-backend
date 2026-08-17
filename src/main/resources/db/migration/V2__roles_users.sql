-- V2: Roles and Users

CREATE TABLE roles (
    id          BIGSERIAL PRIMARY KEY,
    name        VARCHAR(50) NOT NULL,
    description VARCHAR(255),
    created_at  TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by  VARCHAR(100),
    updated_by  VARCHAR(100),
    CONSTRAINT uk_roles_name UNIQUE (name)
);

CREATE TABLE users (
    id              BIGSERIAL PRIMARY KEY,
    organization_id BIGINT,
    username        VARCHAR(100) NOT NULL,
    password_hash   VARCHAR(255) NOT NULL,
    full_name       VARCHAR(150),
    email           VARCHAR(150),
    phone           VARCHAR(50),
    status          VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at      TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by      VARCHAR(100),
    updated_by      VARCHAR(100),
    CONSTRAINT uk_users_username UNIQUE (username),
    CONSTRAINT fk_users_organization FOREIGN KEY (organization_id) REFERENCES organization (id),
    CONSTRAINT ck_users_status CHECK (status IN ('ACTIVE', 'INACTIVE'))
);

CREATE INDEX idx_users_organization ON users (organization_id);
CREATE INDEX idx_users_status ON users (status);

CREATE TABLE user_roles (
    user_id BIGINT NOT NULL,
    role_id BIGINT NOT NULL,
    CONSTRAINT pk_user_roles PRIMARY KEY (user_id, role_id),
    CONSTRAINT fk_user_roles_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_user_roles_role FOREIGN KEY (role_id) REFERENCES roles (id) ON DELETE CASCADE
);

CREATE INDEX idx_user_roles_role ON user_roles (role_id);

INSERT INTO roles (name, description, created_by) VALUES
    ('SUPER_ADMIN',         'Manages organizations',                          'system'),
    ('ORGANIZATION_ADMIN',  'Manages users, dealers, farmers, products, reports', 'system'),
    ('MANAGER',             'Manages dealers, farmers, inventory, reports',    'system'),
    ('DEALER',              'Manages assigned farmers and creates vouchers',   'system'),
    ('ACCOUNTANT',          'Manages payments, ledger, financial reports',     'system'),
    ('FARMER',              'Views own purchases, vouchers, payments',         'system');
