package com.astronity.pos.inventory.service.impl;

import com.astronity.pos.inventory.dto.IngredientRequest;
import com.astronity.pos.inventory.dto.IngredientResponse;
import com.astronity.pos.inventory.entity.Ingredient;
import com.astronity.pos.inventory.exception.IngredientNotFoundException;
import com.astronity.pos.inventory.mapper.IngredientMapper;
import com.astronity.pos.inventory.repository.IngredientRepository;
import com.astronity.pos.inventory.service.IngredientService;
import com.astronity.pos.store.entity.Store;
import com.astronity.pos.store.exception.StoreNotFoundException;
import com.astronity.pos.store.repository.StoreRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class IngredientServiceImpl implements IngredientService {
    private final IngredientRepository ingredientRepository;
    private final StoreRepository storeRepository;
    private final IngredientMapper ingredientMapper;

    @Override
    public IngredientResponse createIngredient(IngredientRequest request)
    {
        Store store = storeRepository.findById(request.storeId())
                .orElseThrow(() -> new StoreNotFoundException(request.storeId()));
        Ingredient ingredient = Ingredient.builder()
                .store(store)
                .name(request.name())
                .sku(request.sku())
                .unit(request.unit())
                .reorderLevel(request.reorderLevel())
                .costPerUnit(request.costPerUnit())
                .stockQty(request.stockQty())
                .build();
        Ingredient savedIngredient = ingredientRepository.save(ingredient);
        return ingredientMapper.toIngredientResponse(savedIngredient);
    }

    @Override
    @Transactional
    public IngredientResponse updateIngredient(Long id, IngredientRequest request)
    {
        Ingredient ingredient = ingredientRepository.findById(id)
                .orElseThrow(() -> new IngredientNotFoundException(id));
        Store store = storeRepository.findById(request.storeId())
                .orElseThrow(() -> new StoreNotFoundException(request.storeId()));

        ingredient.setStore(store);
        ingredient.setName(request.name());
        ingredient.setSku(request.sku());
        ingredient.setUnit(request.unit());
        ingredient.setReorderLevel(request.reorderLevel());
        ingredient.setCostPerUnit(request.costPerUnit());
        ingredient.setStockQty(request.stockQty());

        return ingredientMapper.toIngredientResponse(ingredient);
    }

    @Override
    public void deleteIngredient(Long id) {
        Ingredient ingredient = ingredientRepository.findById(id)
                .orElseThrow(() -> new IngredientNotFoundException(id));

        ingredientRepository.delete(ingredient);
    }

    @Override
    public IngredientResponse getIngredientById(Long id)
    {
        return ingredientMapper.toIngredientResponse(
                ingredientRepository.findById(id)
                        .orElseThrow(() -> new IngredientNotFoundException(id))
        );
    }
}
