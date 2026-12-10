-- Initial schema. Works on MySQL 8+ and on H2 (used by the tests and the demo profile).

CREATE TABLE users (
    id            BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    username      VARCHAR(50)  NOT NULL,
    password_hash VARCHAR(100) NOT NULL,
    role          VARCHAR(20)  NOT NULL,
    created_at    TIMESTAMP(6) NOT NULL,
    CONSTRAINT uk_users_username UNIQUE (username)
);

CREATE TABLE accounts (
    id                  BIGINT        NOT NULL AUTO_INCREMENT PRIMARY KEY,
    account_holder_name VARCHAR(255)  NOT NULL,
    balance             DECIMAL(19,2) NOT NULL,
    owner_username      VARCHAR(50),
    version             BIGINT        NOT NULL DEFAULT 0
);
CREATE INDEX idx_accounts_owner ON accounts (owner_username);

CREATE TABLE transactions (
    id                 BIGINT        NOT NULL AUTO_INCREMENT PRIMARY KEY,
    account_id         BIGINT        NOT NULL,
    type               VARCHAR(20)   NOT NULL,
    amount             DECIMAL(19,2) NOT NULL,
    balance_after      DECIMAL(19,2) NOT NULL,
    related_account_id BIGINT,
    occurred_at        TIMESTAMP(6)  NOT NULL,
    CONSTRAINT fk_transactions_account FOREIGN KEY (account_id) REFERENCES accounts (id)
);
CREATE INDEX idx_transactions_account_time ON transactions (account_id, occurred_at);

CREATE TABLE transfer_records (
    id                 BIGINT        NOT NULL AUTO_INCREMENT PRIMARY KEY,
    username           VARCHAR(50)   NOT NULL,
    idempotency_key    VARCHAR(100)  NOT NULL,
    from_account_id    BIGINT        NOT NULL,
    to_account_id      BIGINT        NOT NULL,
    amount             DECIMAL(19,2) NOT NULL,
    from_balance_after DECIMAL(19,2) NOT NULL,
    to_balance_after   DECIMAL(19,2) NOT NULL,
    created_at         TIMESTAMP(6)  NOT NULL,
    CONSTRAINT uk_transfer_user_key UNIQUE (username, idempotency_key)
);
