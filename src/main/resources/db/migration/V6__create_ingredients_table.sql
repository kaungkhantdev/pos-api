-- Ingredients for stock tracking (Ingredients screen).
-- Created before the menu, because modifiers link to an ingredient.

CREATE TABLE ingredients (
    id            BIGINT        NOT NULL AUTO_INCREMENT,
    store_id      BIGINT        NOT NULL,
    sku           VARCHAR(255)  NULL,
    name          VARCHAR(255)  NOT NULL COMMENT 'e.g. Coffee Beans (Arabica)',
    unit          VARCHAR(50)   NOT NULL COMMENT 'g | ml | pcs',
    reorder_level DECIMAL(12,3) NOT NULL DEFAULT 0,
    cost_per_unit DECIMAL(12,4) NOT NULL DEFAULT 0,
    stock_qty     INT           NOT NULL DEFAULT 0 COMMENT 'changed only together with a stock_movements row',
    PRIMARY KEY (id),
    UNIQUE KEY uk_ingredients_store_sku (store_id, sku),
    CONSTRAINT fk_ingredients_store FOREIGN KEY (store_id) REFERENCES stores (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;
