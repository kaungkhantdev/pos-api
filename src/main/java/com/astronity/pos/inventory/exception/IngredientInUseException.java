package com.astronity.pos.inventory.exception;

import com.astronity.pos.common.exception.BusinessException;
import org.springframework.http.HttpStatus;

public class IngredientInUseException extends BusinessException {
    public IngredientInUseException(Long id, String usedBy) {
        super(HttpStatus.CONFLICT, "INGREDIENT_IN_USE", "Ingredient " + id + " cannot be deleted: " + usedBy);
    }
}
