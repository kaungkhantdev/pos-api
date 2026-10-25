-- Payments and receipts (payment modal, Split payment, refunds, printed receipt).

CREATE TABLE payments (
    id              BIGINT        NOT NULL AUTO_INCREMENT,
    order_id        BIGINT        NOT NULL,
    method          VARCHAR(255)  NOT NULL COMMENT 'cash | card | promptpay',
    amount          DECIMAL(12,2) NOT NULL COMMENT 'negative = refund',
    cash_received   DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    change_given    DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    transaction_ref VARCHAR(255)  NULL,
    user_id         BIGINT        NOT NULL,
    paid_at         DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_payments_paid_at (paid_at),
    CONSTRAINT fk_payments_order FOREIGN KEY (order_id) REFERENCES orders (id),
    CONSTRAINT fk_payments_user  FOREIGN KEY (user_id)  REFERENCES users (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE receipts (
    id         BIGINT       NOT NULL AUTO_INCREMENT,
    order_id   BIGINT       NOT NULL,
    receipt_no VARCHAR(255) NOT NULL COMMENT 'e.g. INV-1043',
    issued_by  BIGINT       NOT NULL COMMENT 'users.id',
    issued_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT fk_receipts_order     FOREIGN KEY (order_id)  REFERENCES orders (id),
    CONSTRAINT fk_receipts_issued_by FOREIGN KEY (issued_by) REFERENCES users (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;
