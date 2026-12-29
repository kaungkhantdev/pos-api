package com.astronity.pos.kitchen.mapper;

import com.astronity.pos.inventory.entity.Ingredient;
import com.astronity.pos.kitchen.dto.ModifierResponse;
import com.astronity.pos.kitchen.entity.Modifier;
import org.springframework.stereotype.Component;

@Component
public class ModifierMapper {
    public ModifierResponse toResponse(Modifier modifier) {
        // a modifier doesn't have to use an ingredient
        Ingredient ingredient = modifier.getIngredient();
        return new ModifierResponse(
                modifier.getId(),
                modifier.getStore().getId(),
                modifier.getStore().getName(),
                ingredient == null ? null : ingredient.getId(),
                ingredient == null ? null : ingredient.getName(),
                modifier.getName(),
                modifier.getPriceDelta(),
                modifier.getIngredientQty(),
                modifier.getIsAvailable()
        );
    }
}
