package com.astronity.pos.table.exception;

import com.astronity.pos.common.exception.BusinessException;
import org.springframework.http.HttpStatus;

public class DuplicateTableNameException extends BusinessException {
    public DuplicateTableNameException(String name) {
        super(HttpStatus.CONFLICT, "TABLE_NAME_EXISTS", "A table named " + name + " already exists");
    }
}
