package com.astronity.pos.inventory.mapper;

import com.astronity.pos.inventory.dto.IngredientResponse;
import com.astronity.pos.inventory.entity.Ingredient;
import org.springframework.stereotype.Component;

@Component
public class IngredientMapper {
    public IngredientResponse toIngredientResponse(Ingredient ingredient) {
        return new IngredientResponse(
                ingredient.getId(),
                ingredient.getStore().getId(),
                ingredient.getStore().getName(),
                ingredient.getName(),
                ingredient.getSku(),
                ingredient.getUnit(),
                ingredient.getReorderLevel(),
                ingredient.getCostPerUnit(),
                ingredient.getStockQty()
        );
    }
}
