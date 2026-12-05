package com.astronity.pos.kitchen.exception;

import com.astronity.pos.common.exception.BusinessException;
import org.springframework.http.HttpStatus;

public class ModifierInUseException extends BusinessException {
    public ModifierInUseException(Long id) {
        super(HttpStatus.CONFLICT, "MODIFIER_IN_USE",
                "Modifier " + id + " cannot be deleted: it has been ordered. Mark it unavailable instead.");
    }
}
