-- Orders, their items and tables, and kitchen / bar tickets
-- (POS, Orders, Kitchen Display and Barista Display screens).

CREATE TABLE orders (
    id          BIGINT        NOT NULL AUTO_INCREMENT,
    store_id    BIGINT        NOT NULL,
    order_no    VARCHAR(255)  NULL COMMENT 'e.g. ORD-1042, A-230, D-117',
    order_type  VARCHAR(255)  NULL COMMENT 'dine_in | takeaway | delivery',
    status      VARCHAR(255)  NOT NULL DEFAULT 'open' COMMENT 'open | served | paid | completed | cancel',
    description TEXT          NULL,
    customer_id BIGINT        NULL COMMENT 'NULL = walk-in',
    user_id     BIGINT        NOT NULL COMMENT 'cashier',
    guests      INT           NULL,
    subtotal    DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    tax_rate    DECIMAL(5,2)  NOT NULL,
    tax_amount  DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    total       DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    note        VARCHAR(255)  NULL,
    opened_at   DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    closed_at   DATETIME      NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_orders_store_order_no (store_id, order_no),
    KEY idx_orders_store_status (store_id, status),
    KEY idx_orders_store_opened_at (store_id, opened_at),
    CONSTRAINT fk_orders_store    FOREIGN KEY (store_id)    REFERENCES stores (id),
    CONSTRAINT fk_orders_customer FOREIGN KEY (customer_id) REFERENCES customers (id),
    CONSTRAINT fk_orders_user     FOREIGN KEY (user_id)     REFERENCES users (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE order_tables (
    order_id BIGINT NOT NULL,
    table_id BIGINT NOT NULL,
    PRIMARY KEY (order_id, table_id),
    KEY idx_order_tables_table (table_id),
    CONSTRAINT fk_order_tables_order FOREIGN KEY (order_id) REFERENCES orders (id)        ON DELETE CASCADE,
    CONSTRAINT fk_order_tables_table FOREIGN KEY (table_id) REFERENCES dining_tables (id) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE kitchen_tickets (
    id            BIGINT       NOT NULL AUTO_INCREMENT,
    order_id      BIGINT       NOT NULL,
    station_id    BIGINT       NOT NULL,
    ticket_no     VARCHAR(255) NOT NULL COMMENT 'e.g. KOT-1042',
    status        ENUM('queued', 'preparing', 'ready', 'served') NOT NULL DEFAULT 'queued',
    is_priority   BOOLEAN      NOT NULL DEFAULT FALSE,
    sort_position INT          NOT NULL DEFAULT 0,
    created_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    started_at    DATETIME     NULL,
    ready_at      DATETIME     NULL,
    served_at     DATETIME     NULL,
    PRIMARY KEY (id),
    KEY idx_kitchen_tickets_station_status (station_id, status),
    CONSTRAINT fk_kitchen_tickets_order   FOREIGN KEY (order_id)   REFERENCES orders (id),
    CONSTRAINT fk_kitchen_tickets_station FOREIGN KEY (station_id) REFERENCES stations (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE order_items (
    id                BIGINT        NOT NULL AUTO_INCREMENT,
    store_id          BIGINT        NOT NULL,
    order_id          BIGINT        NOT NULL,
    product_id        BIGINT        NOT NULL,
    kitchen_ticket_id BIGINT        NULL COMMENT 'NULL until sent to the kitchen / bar',
    unit_price        DECIMAL(12,2) NOT NULL COMMENT 'snapshot',
    product_name      TEXT          NULL COMMENT 'snapshot',
    qty               INT           NOT NULL,
    line_total        DECIMAL(12,2) NOT NULL,
    note              VARCHAR(255)  NULL,
    status            VARCHAR(255)  NOT NULL DEFAULT 'pending' COMMENT 'pending | sent | void',
    PRIMARY KEY (id),
    CONSTRAINT fk_order_items_store          FOREIGN KEY (store_id)          REFERENCES stores (id),
    CONSTRAINT fk_order_items_order          FOREIGN KEY (order_id)          REFERENCES orders (id),
    CONSTRAINT fk_order_items_product        FOREIGN KEY (product_id)        REFERENCES products (id),
    CONSTRAINT fk_order_items_kitchen_ticket FOREIGN KEY (kitchen_ticket_id) REFERENCES kitchen_tickets (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE order_item_modifiers (
    id            BIGINT        NOT NULL AUTO_INCREMENT,
    store_id      BIGINT        NOT NULL,
    order_item_id BIGINT        NOT NULL,
    modifier_id   BIGINT        NOT NULL,
    name          TEXT          NULL COMMENT 'snapshot',
    price_delta   DECIMAL(12,2) NOT NULL COMMENT 'snapshot',
    PRIMARY KEY (id),
    CONSTRAINT fk_order_item_modifiers_store      FOREIGN KEY (store_id)      REFERENCES stores (id),
    CONSTRAINT fk_order_item_modifiers_order_item FOREIGN KEY (order_item_id) REFERENCES order_items (id),
    CONSTRAINT fk_order_item_modifiers_modifier   FOREIGN KEY (modifier_id)   REFERENCES modifiers (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE kitchen_ticket_items (
    kitchen_ticket_id BIGINT        NOT NULL,
    order_item_id     BIGINT        NOT NULL,
    qty               DECIMAL(12,3) NOT NULL,
    PRIMARY KEY (kitchen_ticket_id, order_item_id),
    CONSTRAINT fk_kitchen_ticket_items_ticket     FOREIGN KEY (kitchen_ticket_id) REFERENCES kitchen_tickets (id) ON DELETE CASCADE,
    CONSTRAINT fk_kitchen_ticket_items_order_item FOREIGN KEY (order_item_id)     REFERENCES order_items (id)     ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;
