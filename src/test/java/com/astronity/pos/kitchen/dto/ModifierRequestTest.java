package com.astronity.pos.kitchen.dto;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

public class ModifierRequestTest {
    private static ValidatorFactory factory;
    private static Validator validator;

    @BeforeAll
    static void setUp() {
        factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @AfterAll
    static void tearDown() {
        factory.close();
    }

    private static ModifierRequest request(Long ingredientId, BigDecimal ingredientQty) {
        return new ModifierRequest(1L, ingredientId, "Extra cheese", BigDecimal.TEN, ingredientQty, true);
    }

    @Test
    void allowsAModifierWithoutIngredient() {
        assertTrue(validator.validate(request(null, null)).isEmpty());
    }

    @Test
    void allowsAnIngredientWithItsAmount() {
        assertTrue(validator.validate(request(3L, BigDecimal.valueOf(20))).isEmpty());
    }

    @Test
    void needsAnAmountWithAnIngredient() {
        for (BigDecimal qty : new BigDecimal[]{null, BigDecimal.ZERO}) {
            Set<ConstraintViolation<ModifierRequest>> errors = validator.validate(request(3L, qty));
            assertEquals(1, errors.size());
            // reported on the field, so pos-web can show it under the amount input
            assertEquals("ingredientQty", errors.iterator().next().getPropertyPath().toString());
        }
    }

    @Test
    void refusesANegativePrice() {
        var negative = new ModifierRequest(1L, null, "Discount", BigDecimal.valueOf(-5), null, true);
        assertFalse(validator.validate(negative).isEmpty());
    }
}
