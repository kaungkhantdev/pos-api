-- Void and refund details (Orders screen, flowchart 11).
--
-- A voided item stays on the order for reports, crossed out on its kitchen ticket,
-- so it needs to say why and who voided it.
-- A refund is a payments row with a negative amount; it records why, any note,
-- and the manager who approved it.

ALTER TABLE order_items
    ADD COLUMN void_reason VARCHAR(255) NULL COMMENT 'set when status = void' AFTER status,
    ADD COLUMN voided_by   BIGINT       NULL COMMENT 'users.id'               AFTER void_reason,
    ADD COLUMN voided_at   DATETIME     NULL                                  AFTER voided_by,
    ADD CONSTRAINT fk_order_items_voided_by FOREIGN KEY (voided_by) REFERENCES users (id);

ALTER TABLE payments
    ADD COLUMN reason      VARCHAR(255) NULL COMMENT 'refunds: e.g. Item missing'     AFTER transaction_ref,
    ADD COLUMN note        TEXT         NULL COMMENT 'refunds: free text'             AFTER reason,
    ADD COLUMN approved_by BIGINT       NULL COMMENT 'refunds: users.id of the manager' AFTER user_id,
    ADD CONSTRAINT fk_payments_approved_by FOREIGN KEY (approved_by) REFERENCES users (id);
