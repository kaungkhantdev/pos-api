-- Cost tracking, so profit can be worked out per order.
--
-- Costs are copied onto the order when it is sold (like unit_price already is), so a later
-- change to an ingredient price or a recipe never changes the profit of past orders.
--
-- Profit of an order (excluding VAT when stores.prices_include_tax):
--   revenue = subtotal - discount_amount (- tax_amount if prices include tax)
--   profit  = revenue - total_cost
--
-- NULL cost = not recorded (orders sold before this migration). Leave those out of profit
-- reports instead of counting them as zero cost.

-- ---------------------------------------------------------------------------
-- Where a cost comes from
-- ---------------------------------------------------------------------------

-- Bought-in products (bottled drinks, ready-made cakes) have no recipe, so they need their own cost.
ALTER TABLE products
    ADD COLUMN cost_price DECIMAL(12,4) NULL
        COMMENT 'cost of one unit for bought-in products; NULL = cost from recipe_items x ingredients.cost_per_unit'
        AFTER price;

-- What was paid per unit on a stock-in, so ingredients.cost_per_unit can be kept as a running
-- average. On a sale movement: the unit cost that was charged to the order.
ALTER TABLE stock_movements
    ADD COLUMN unit_cost DECIMAL(12,4) NULL
        COMMENT 'stock_in: price paid per unit; sale: cost per unit used for the order; NULL = not recorded'
        AFTER qty_change;

-- ---------------------------------------------------------------------------
-- Cost copied onto the order when it is sold
-- ---------------------------------------------------------------------------

ALTER TABLE order_items
    ADD COLUMN unit_cost DECIMAL(12,4) NULL
        COMMENT 'snapshot: cost of one unit (recipe or products.cost_price), modifiers not included'
        AFTER unit_price,
    ADD COLUMN line_cost DECIMAL(12,2) NULL
        COMMENT 'snapshot: (unit_cost + its modifiers'' unit_cost) x qty'
        AFTER line_total;

ALTER TABLE order_item_modifiers
    ADD COLUMN unit_cost DECIMAL(12,4) NULL
        COMMENT 'snapshot: modifiers.ingredient_qty x ingredients.cost_per_unit, per item'
        AFTER price_delta;

-- Sum of line_cost of the order's non-void items, kept on the order so reports don't
-- have to join every item.
ALTER TABLE orders
    ADD COLUMN total_cost DECIMAL(12,2) NULL
        COMMENT 'sum of order_items.line_cost (status <> void); NULL = not recorded'
        AFTER total;
