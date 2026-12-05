package com.astronity.pos.common.audit;

/** audit_logs.action: what the Activity log can show */
public enum AuditAction {
    signin,
    failed_signin,
    void_item,
    void_order,
    refund,
    stock_adjust,
    /** a user or role was created, changed or removed */
    staff_change
}
