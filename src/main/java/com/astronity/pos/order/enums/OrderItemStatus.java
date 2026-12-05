package com.astronity.pos.order.enums;

/** order_items.status */
public enum OrderItemStatus {
    /** in the cart, not sent to the kitchen / bar yet */
    pending,
    /** on a kitchen ticket */
    sent,
    /** removed after it was sent; kept for reports, crossed out on the ticket */
    void_
    ;

    /** the value stored in the database ("void" is a Java keyword) */
    public String dbValue() {
        return this == void_ ? "void" : name();
    }

    public static OrderItemStatus fromDb(String value) {
        return "void".equals(value) ? void_ : valueOf(value);
    }
}
