-- Recipes: how much of each ingredient one product uses (Edit Product, stock deduction).
-- Created after the menu, because each row links a product to an ingredient.

CREATE TABLE recipe_items (
    product_id    BIGINT        NOT NULL,
    ingredient_id BIGINT        NOT NULL,
    qty           DECIMAL(12,3) NOT NULL,
    PRIMARY KEY (product_id, ingredient_id),
    CONSTRAINT fk_recipe_items_product    FOREIGN KEY (product_id)    REFERENCES products (id)    ON DELETE CASCADE,
    CONSTRAINT fk_recipe_items_ingredient FOREIGN KEY (ingredient_id) REFERENCES ingredients (id) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;
