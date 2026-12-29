package com.astronity.pos.order.enums;

/** how orders.discount_value is read */
public enum DiscountType {
    /** discount_value is a percentage of the subtotal, e.g. 10 = 10% */
    percent,
    /** discount_value is baht, e.g. 85 = ฿85 */
    amount
}
