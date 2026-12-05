package com.astronity.pos.inventory.service;

import com.astronity.pos.inventory.dto.CreateIngredientRequest;
import com.astronity.pos.inventory.dto.IngredientOptionResponse;
import com.astronity.pos.inventory.dto.IngredientResponse;
import com.astronity.pos.inventory.dto.UpdateIngredientRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface IngredientService {
    /** @param username who created it, recorded on the opening stock movement */
    IngredientResponse createIngredient(CreateIngredientRequest request, String username);
    IngredientResponse updateIngredient(Long id, UpdateIngredientRequest request);
    void deleteIngredient(Long id);
    IngredientResponse getIngredientById(Long id);
    Page<IngredientResponse> getIngredientsByStoreId(Long storeId, Pageable pageable);
    List<IngredientOptionResponse> getIngredientOptionsByStoreId(Long storeId);
}
