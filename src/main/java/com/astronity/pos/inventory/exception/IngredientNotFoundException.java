package com.astronity.pos.inventory.exception;

import com.astronity.pos.common.exception.NotFoundException;

public class IngredientNotFoundException extends NotFoundException {
    public IngredientNotFoundException(Long id) {
        super("INGREDIENT_NOT_FOUND", "Ingredient " + id + " is not found");
    }
}
