package com.astronity.pos.kitchen.mapper;

import com.astronity.pos.kitchen.dto.ModifierResponse;
import com.astronity.pos.kitchen.entity.Modifier;
import org.springframework.stereotype.Component;

@Component
public class ModifierMapper {
    public ModifierResponse toResponse(Modifier modifier) {
        return new ModifierResponse(
                modifier.getId(),
                modifier.getStore().getId(),
                modifier.getStore().getName(),
                modifier.getIngredient().getId(),
                modifier.getIngredient().getName(),
                modifier.getName(),
                modifier.getPriceDelta(),
                modifier.getIngredientQty(),
                modifier.getIsAvailable()
        );
    }
}
