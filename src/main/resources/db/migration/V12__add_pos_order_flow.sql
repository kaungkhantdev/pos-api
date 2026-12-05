-- POS order flow (Order Line screen): discount, hold / resume, takeaway pickup numbers,
-- delivery details and saved customer addresses.
--
-- Already covered by earlier migrations, so nothing is added for them:
--   cart lines + modifiers + line notes  -> order_items, order_item_modifiers (V9)
--   order type, table, customer          -> orders.order_type, order_tables, orders.customer_id (V9)
--   send to kitchen                      -> kitchen_tickets (V9)
--   split payment, cash / change         -> one payments row per method (V10)
--   receipt                              -> receipts (V10)
--   sold out                             -> products.is_available (V7)

-- ---------------------------------------------------------------------------
-- Orders: discount, hold, pickup number
-- ---------------------------------------------------------------------------
ALTER TABLE orders
    MODIFY COLUMN status VARCHAR(255) NOT NULL DEFAULT 'open'
        COMMENT 'open | held | served | paid | completed | cancel',
    ADD COLUMN discount_type   VARCHAR(20)   NULL                 COMMENT 'percent | amount; NULL = no discount' AFTER subtotal,
    ADD COLUMN discount_value  DECIMAL(12,2) NOT NULL DEFAULT 0.00 COMMENT 'as entered: 10 (= 10%) or 85 (= ฿85)' AFTER discount_type,
    ADD COLUMN discount_amount DECIMAL(12,2) NOT NULL DEFAULT 0.00 COMMENT 'baht taken off the subtotal, capped at the subtotal' AFTER discount_value,
    ADD COLUMN pickup_no       VARCHAR(20)   NULL                 COMMENT 'takeaway: e.g. A-232, from order_sequences' AFTER order_no,
    ADD COLUMN held_at         DATETIME      NULL                 COMMENT 'set by Hold, cleared on resume' AFTER opened_at,
    ADD KEY idx_orders_store_pickup_no (store_id, pickup_no);

-- Per-store, per-day counters, e.g. takeaway pickup numbers that restart each day.
-- Take the next number in the same transaction as the order:
--   INSERT INTO order_sequences (store_id, name, business_date, last_number)
--   VALUES (?, 'pickup', CURRENT_DATE, LAST_INSERT_ID(1))
--   ON DUPLICATE KEY UPDATE last_number = LAST_INSERT_ID(last_number + 1);
--   SELECT LAST_INSERT_ID();
CREATE TABLE order_sequences (
    store_id      BIGINT      NOT NULL,
    name          VARCHAR(50) NOT NULL COMMENT 'pickup',
    business_date DATE        NOT NULL,
    last_number   INT         NOT NULL DEFAULT 0,
    PRIMARY KEY (store_id, name, business_date),
    CONSTRAINT fk_order_sequences_store FOREIGN KEY (store_id) REFERENCES stores (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

-- ---------------------------------------------------------------------------
-- Customers: saved delivery addresses (fills in "Deliver to" on the POS)
-- ---------------------------------------------------------------------------
CREATE TABLE customer_addresses (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    store_id    BIGINT       NOT NULL,
    customer_id BIGINT       NOT NULL,
    label       VARCHAR(50)  NULL COMMENT 'e.g. Home, Office',
    address     TEXT         NOT NULL,
    note        VARCHAR(255) NULL COMMENT 'e.g. gate code, landmark',
    is_default  BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_customer_addresses_customer (customer_id),
    CONSTRAINT fk_customer_addresses_store    FOREIGN KEY (store_id)    REFERENCES stores (id),
    CONSTRAINT fk_customer_addresses_customer FOREIGN KEY (customer_id) REFERENCES customers (id) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

-- ---------------------------------------------------------------------------
-- Delivery details for an order (one row per delivery order).
-- A snapshot: editing or deleting the customer's saved address doesn't change past orders.
-- ---------------------------------------------------------------------------
CREATE TABLE order_deliveries (
    order_id            BIGINT       NOT NULL,
    customer_address_id BIGINT       NULL COMMENT 'the saved address it came from, if any',
    recipient_name      VARCHAR(255) NULL,
    phone               VARCHAR(50)  NULL,
    address             TEXT         NOT NULL,
    note                VARCHAR(255) NULL COMMENT 'for the rider',
    created_at          DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at          DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (order_id),
    CONSTRAINT fk_order_deliveries_order            FOREIGN KEY (order_id)            REFERENCES orders (id) ON DELETE CASCADE,
    CONSTRAINT fk_order_deliveries_customer_address FOREIGN KEY (customer_address_id) REFERENCES customer_addresses (id) ON DELETE SET NULL
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;
