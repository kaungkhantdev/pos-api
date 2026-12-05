package com.astronity.pos.inventory.enums;

/** what a stock movement is about */
public enum StockItemKind {
    ingredient,
    /** a bought-in product (products.track_stock = true) */
    product
}
