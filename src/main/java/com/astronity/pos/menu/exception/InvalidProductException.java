package com.astronity.pos.menu.exception;

import com.astronity.pos.common.exception.BusinessException;
import org.springframework.http.HttpStatus;

/** The request is well-formed but breaks a menu item rule (e.g. a tracked item with a recipe). */
public class InvalidProductException extends BusinessException {
    private InvalidProductException(String code, String message) {
        super(HttpStatus.BAD_REQUEST, code, message);
    }

    public static InvalidProductException recipeNotAllowed() {
        return new InvalidProductException("PRODUCT_RECIPE_NOT_ALLOWED",
                "A stock-tracked item can't have a recipe. Turn off Track stock, or remove the recipe.");
    }

    public static InvalidProductException recipeRequired() {
        return new InvalidProductException("PRODUCT_RECIPE_REQUIRED",
                "Add at least one recipe ingredient, or turn on Track stock for a bought-in item.");
    }

    public static InvalidProductException duplicateIngredient(Long ingredientId) {
        return new InvalidProductException("PRODUCT_RECIPE_DUPLICATE_INGREDIENT",
                "Ingredient " + ingredientId + " is in the recipe more than once.");
    }
}
