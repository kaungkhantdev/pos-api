package com.astronity.pos.inventory.service;

import com.astronity.pos.inventory.dto.IngredientRequest;
import com.astronity.pos.inventory.dto.IngredientResponse;

public interface IngredientService {
    IngredientResponse createIngredient(IngredientRequest request);
    IngredientResponse updateIngredient(Long id, IngredientRequest request);
    void deleteIngredient(Long id);
    IngredientResponse getIngredientById(Long id);
}
