CREATE SEQUENCE client_idt_client_seq START WITH 1 INCREMENT BY 1;
CREATE SEQUENCE balance_idt_balance_seq START WITH 1 INCREMENT BY 1;
CREATE SEQUENCE operation_idt_operation_seq START WITH 1 INCREMENT BY 1;

CREATE TABLE client (
    idt_client BIGINT NOT NULL DEFAULT nextval('client_idt_client_seq'),
    client_id UUID NOT NULL,
    full_name TEXT NOT NULL,
    status VARCHAR(8) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_client PRIMARY KEY (idt_client),
    CONSTRAINT uq_client_client_id UNIQUE (client_id),
    CONSTRAINT ck_client_status CHECK (status IN ('ACTIVE', 'INACTIVE')),
    CONSTRAINT ck_client_full_name CHECK (length(trim(full_name)) > 0)
);

CREATE TABLE balance (
    idt_balance BIGINT NOT NULL DEFAULT nextval('balance_idt_balance_seq'),
    idt_client BIGINT NOT NULL,
    total_balance NUMERIC(19, 2) NOT NULL DEFAULT 0.00,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_balance PRIMARY KEY (idt_balance),
    CONSTRAINT uq_balance_client UNIQUE (idt_client),
    CONSTRAINT fk_balance_client FOREIGN KEY (idt_client)
        REFERENCES client (idt_client)
);

CREATE TABLE operation (
    idt_operation BIGINT NOT NULL DEFAULT nextval('operation_idt_operation_seq'),
    idt_balance BIGINT NOT NULL,
    operation_id UUID NOT NULL,
    operation_type VARCHAR(6) NOT NULL,
    amount NUMERIC(19, 2) NOT NULL,
    description VARCHAR(500) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_operation PRIMARY KEY (idt_operation),
    CONSTRAINT uq_operation_operation_id UNIQUE (operation_id),
    CONSTRAINT fk_operation_balance FOREIGN KEY (idt_balance)
        REFERENCES balance (idt_balance),
    CONSTRAINT ck_operation_type_amount CHECK (
        (operation_type = 'CREDIT' AND amount > 0)
        OR (operation_type = 'DEBIT' AND amount < 0)
    ),
    CONSTRAINT ck_operation_description CHECK (length(trim(description)) > 0)
);

CREATE INDEX idx_operation_balance_created_at
    ON operation (idt_balance, created_at DESC);
