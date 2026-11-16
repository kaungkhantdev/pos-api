package com.astronity.pos.kitchen.exception;

import com.astronity.pos.common.exception.NotFoundException;

public class ModifierNotFoundException extends NotFoundException {
    public ModifierNotFoundException(Long id)
    {
        super("MODIFIER_NOT_FOUND", "Modifier Id " + id + " is not found");
    }
}
