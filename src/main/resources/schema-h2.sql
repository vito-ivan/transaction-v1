-- =========================================================

-- Schema for Account Service API (H2)

DROP TABLE IF EXISTS transactions;

CREATE TABLE transactions (
    transaction_id UUID PRIMARY KEY,
    account_id UUID NULL,
    source_account_id UUID NULL,
    destination_account_id UUID NULL,
    transaction_type VARCHAR(20) NOT NULL,
    amount DECIMAL(19,2) NOT NULL,
    currency VARCHAR(3) NOT NULL,
    description VARCHAR(100) NULL,
    status VARCHAR(20) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL
);

-- Sugerencias de configuración Spring (application.yml):
-- spring.jpa.hibernate.ddl-auto=none
-- spring.sql.init.mode=always
-- spring.h2.console.enabled=true
