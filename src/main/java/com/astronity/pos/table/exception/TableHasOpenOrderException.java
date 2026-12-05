package com.astronity.pos.table.exception;

import com.astronity.pos.common.exception.BusinessException;
import org.springframework.http.HttpStatus;

/** a table with an unpaid order can't be freed or deleted, so no bill is lost (flowchart 06) */
public class TableHasOpenOrderException extends BusinessException {
    public TableHasOpenOrderException(String name) {
        super(HttpStatus.CONFLICT, "TABLE_HAS_OPEN_ORDER",
                "Table " + name + " has an unpaid order. Take payment or move the order first.");
    }
}
