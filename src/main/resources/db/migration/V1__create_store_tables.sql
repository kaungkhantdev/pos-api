-- Store
CREATE TABLE stores (
    id                  BIGINT        NOT NULL AUTO_INCREMENT,
    name                VARCHAR(255)  NOT NULL,
    address             TEXT          NOT NULL,
    phone               VARCHAR(255)  NOT NULL,
    tax_id              TEXT          NOT NULL,
    currency            CHAR(3)       NOT NULL DEFAULT 'THB',
    tax_rate            DECIMAL(5,2)  NOT NULL DEFAULT 7.00,
    prices_include_tax  BOOLEAN       NOT NULL DEFAULT TRUE,
    receipt_header      TEXT          NULL,
    receipt_footer      TEXT          NULL,
    paper_size          VARCHAR(10)   NULL COMMENT '80mm | 58mm',
    receipt_copies      INT           NOT NULL DEFAULT 1,
    auto_print_ticket   BOOLEAN       NOT NULL DEFAULT FALSE,
    auto_print_receipt  BOOLEAN       NOT NULL DEFAULT FALSE,
    open_drawer_on_cash BOOLEAN       NOT NULL DEFAULT FALSE,

    PRIMARY KEY (id),
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

-- Payment Method
CREATE TABLE payment_methods (
    id         BIGINT       NOT NULL AUTO_INCREMENT,
    store_id   BIGINT       NOT NULL,
    code       VARCHAR(255) NOT NULL COMMENT 'cash | card | promptpay',
    is_enabled BOOLEAN      NOT NULL DEFAULT TRUE,

    PRIMARY KEY (id),
    UNIQUE KEY uk_payment_methods_store_code (store_id, code),
    CONSTRAINT fk_payment_methods_store FOREIGN KEY (store_id) REFERENCES stores (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

-- Printer
CREATE TABLE printers (
    id         BIGINT       NOT NULL AUTO_INCREMENT,
    store_id   BIGINT       NOT NULL,
    name       VARCHAR(255) NOT NULL COMMENT 'e.g. EPSON TM-T88VI (Counter)',
    purpose    VARCHAR(255) NULL COMMENT 'receipt | kitchen | bar',
    connection VARCHAR(255) NOT NULL COMMENT 'usb | network | bluetooth',

    PRIMARY KEY (id),
    CONSTRAINT fk_printers_store FOREIGN KEY (store_id) REFERENCES stores (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;
