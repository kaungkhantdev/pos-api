-- Customers and the table floor plan (Customers and Tables screens).

CREATE TABLE customers (
    id            BIGINT        NOT NULL AUTO_INCREMENT,
    store_id      BIGINT        NOT NULL,
    full_name     VARCHAR(255)  NULL,
    phone         TEXT          NULL,
    email         TEXT          NULL,
    total_spent   DECIMAL(12,2) NULL DEFAULT 0.00 COMMENT 'cached, updated on payment',
    last_visit_at DATETIME      NULL COMMENT 'cached, updated on payment',
    PRIMARY KEY (id),
    CONSTRAINT fk_customers_store FOREIGN KEY (store_id) REFERENCES stores (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE dining_tables (
    id                   BIGINT       NOT NULL AUTO_INCREMENT,
    store_id             BIGINT       NOT NULL,
    name                 VARCHAR(255) NOT NULL COMMENT 'e.g. T1',
    section              TEXT         NOT NULL COMMENT 'Main Hall | Terrace | Bar | Private Room',
    seat                 VARCHAR(255) NOT NULL,
    status               VARCHAR(255) NOT NULL DEFAULT 'available' COMMENT 'available | occupied | reserved | billing',
    reserved_for         DATETIME     NULL,
    reserved_customer_id BIGINT       NULL,
    pos_x                INT          NULL,
    pos_y                INT          NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_dining_tables_store_name (store_id, name),
    CONSTRAINT fk_dining_tables_store             FOREIGN KEY (store_id)             REFERENCES stores (id),
    CONSTRAINT fk_dining_tables_reserved_customer FOREIGN KEY (reserved_customer_id) REFERENCES customers (id) ON DELETE SET NULL
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;
