-- Stock history for ingredients and bought-in products
-- (Stock In, Adjust Stock, sales deduction, Movement History).

CREATE TABLE stock_movements (
    id            BIGINT        NOT NULL AUTO_INCREMENT,
    product_id    BIGINT        NULL,
    ingredient_id BIGINT        NULL,
    type          ENUM('stock_in', 'sale', 'adjustment') NOT NULL,
    qty_change    DECIMAL(12,3) NOT NULL,
    balance_after DECIMAL(12,3) NOT NULL,
    reason        VARCHAR(255)  NOT NULL COMMENT 'e.g. damaged | expired | count_correction | theft_loss',
    note          TEXT          NULL,
    order_id      BIGINT        NULL COMMENT 'set for sale movements',
    user_id       BIGINT        NULL,
    created_at    DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_stock_movements_product_created (product_id, created_at),
    KEY idx_stock_movements_ingredient_created (ingredient_id, created_at),
    CONSTRAINT fk_stock_movements_product    FOREIGN KEY (product_id)    REFERENCES products (id),
    CONSTRAINT fk_stock_movements_ingredient FOREIGN KEY (ingredient_id) REFERENCES ingredients (id),
    CONSTRAINT fk_stock_movements_order      FOREIGN KEY (order_id)      REFERENCES orders (id),
    CONSTRAINT fk_stock_movements_user       FOREIGN KEY (user_id)       REFERENCES users (id),
    CONSTRAINT chk_stock_movements_one_item  CHECK ((product_id IS NULL) <> (ingredient_id IS NULL))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;
