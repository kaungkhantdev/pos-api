-- Stations, categories, products and modifiers
-- (Categories and Products screens and the POS product grid).
-- Stations belong to the kitchen feature but are created here, because every product is routed to one.

CREATE TABLE stations (
    id         BIGINT       NOT NULL AUTO_INCREMENT,
    store_id   BIGINT       NOT NULL,
    name       VARCHAR(255) NOT NULL COMMENT 'e.g. Kitchen, Bar',
    type       VARCHAR(50)  NOT NULL COMMENT 'kitchen | bar',
    printer_id BIGINT       NULL COMMENT 'NULL = display (KDS) only',
    PRIMARY KEY (id),
    CONSTRAINT fk_stations_store   FOREIGN KEY (store_id)   REFERENCES stores (id),
    CONSTRAINT fk_stations_printer FOREIGN KEY (printer_id) REFERENCES printers (id) ON DELETE SET NULL
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE categories (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    store_id    BIGINT       NOT NULL,
    name        VARCHAR(255) NOT NULL COMMENT 'e.g. Hot Coffee',
    description TEXT         NULL,
    sort_order  INT          NOT NULL DEFAULT 0,
    is_active   BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT fk_categories_store FOREIGN KEY (store_id) REFERENCES stores (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE products (
    id           BIGINT        NOT NULL AUTO_INCREMENT,
    store_id     BIGINT        NOT NULL,
    category_id  BIGINT        NOT NULL,
    station_id   BIGINT        NOT NULL COMMENT 'where its ticket is routed',
    sku          VARCHAR(255)  NULL COMMENT 'e.g. SKU-0087',
    barcode      VARCHAR(255)  NULL,
    name         VARCHAR(255)  NOT NULL,
    description  TEXT          NULL,
    price        DECIMAL(12,2) NOT NULL,
    image_url    TEXT          NOT NULL,
    is_available BOOLEAN       NOT NULL DEFAULT TRUE,
    is_favorite  BOOLEAN       NOT NULL DEFAULT FALSE,
    track_stock  BOOLEAN       NOT NULL DEFAULT FALSE,
    stock_qty    INT           NOT NULL DEFAULT 0 COMMENT 'bought-in items only; changed with a stock_movements row',
    PRIMARY KEY (id),
    UNIQUE KEY uk_products_store_sku (store_id, sku),
    KEY idx_products_store_barcode (store_id, barcode),
    CONSTRAINT fk_products_store    FOREIGN KEY (store_id)    REFERENCES stores (id),
    CONSTRAINT fk_products_category FOREIGN KEY (category_id) REFERENCES categories (id),
    CONSTRAINT fk_products_station  FOREIGN KEY (station_id)  REFERENCES stations (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE modifiers (
    id             BIGINT        NOT NULL AUTO_INCREMENT,
    store_id       BIGINT        NOT NULL,
    ingredient_id  BIGINT        NULL COMMENT 'stock deducted when chosen',
    name           VARCHAR(255)  NOT NULL COMMENT 'e.g. Oat milk',
    price_delta    DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    ingredient_qty DECIMAL(12,3) NULL,
    is_available   BOOLEAN       NOT NULL DEFAULT FALSE,
    PRIMARY KEY (id),
    CONSTRAINT fk_modifiers_store      FOREIGN KEY (store_id)      REFERENCES stores (id),
    CONSTRAINT fk_modifiers_ingredient FOREIGN KEY (ingredient_id) REFERENCES ingredients (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

CREATE TABLE product_modifiers (
    product_id  BIGINT NOT NULL,
    modifier_id BIGINT NOT NULL,
    PRIMARY KEY (product_id, modifier_id),
    CONSTRAINT fk_product_modifiers_product  FOREIGN KEY (product_id)  REFERENCES products (id)  ON DELETE CASCADE,
    CONSTRAINT fk_product_modifiers_modifier FOREIGN KEY (modifier_id) REFERENCES modifiers (id) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;
