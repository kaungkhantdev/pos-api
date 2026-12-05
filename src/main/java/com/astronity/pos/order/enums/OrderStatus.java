package com.astronity.pos.order.enums;

public enum OrderStatus {
    open,
    /** set aside with Hold on the POS; back to open when resumed (see orders.held_at) */
    held,
    served,
    paid,
    completed,
    cancel
}
