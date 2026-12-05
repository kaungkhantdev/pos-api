package com.astronity.pos.table.exception;

import com.astronity.pos.common.exception.BusinessException;
import org.springframework.http.HttpStatus;

/** e.g. transferring a party to a table that is already occupied */
public class TableNotAvailableException extends BusinessException {
    public TableNotAvailableException(String name) {
        super(HttpStatus.CONFLICT, "TABLE_NOT_AVAILABLE", "Table " + name + " isn't available");
    }
}
