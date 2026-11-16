package com.astronity.pos.kitchen.service.impl;

import com.astronity.pos.inventory.entity.Ingredient;
import com.astronity.pos.inventory.exception.IngredientNotFoundException;
import com.astronity.pos.inventory.repository.IngredientRepository;
import com.astronity.pos.kitchen.dto.ModifierRequest;
import com.astronity.pos.kitchen.dto.ModifierResponse;
import com.astronity.pos.kitchen.entity.Modifier;
import com.astronity.pos.kitchen.exception.ModifierNotFoundException;
import com.astronity.pos.kitchen.mapper.ModifierMapper;
import com.astronity.pos.kitchen.repository.ModifierRepository;
import com.astronity.pos.kitchen.service.ModifierService;
import com.astronity.pos.store.entity.Store;
import com.astronity.pos.store.exception.StoreNotFoundException;
import com.astronity.pos.store.repository.StoreRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ModifierServiceImpl implements ModifierService {
    private final ModifierRepository modifierRepository;
    private final IngredientRepository ingredientRepository;
    private final StoreRepository storeRepository;
    private final ModifierMapper modifierMapper;

    @Override
    public ModifierResponse createModifier(ModifierRequest request) {
        Ingredient ingredient = ingredientRepository.findById(request.ingredientId())
                .orElseThrow(() -> new IngredientNotFoundException(request.ingredientId()));
        Store store = storeRepository.findById(request.storeId())
                .orElseThrow(() ->  new StoreNotFoundException(request.storeId()));

        Modifier modifier = Modifier.builder()
                .ingredient(ingredient)
                .store(store)
                .name(request.name())
                .priceDelta(request.priceDelta())
                .ingredientQty(request.ingredientQty())
                .isAvailable(request.isAvailable())
                .build();
        return modifierMapper.toResponse(modifierRepository.save(modifier));
    }

    @Override
    @Transactional
    public ModifierResponse updateModifier(Long id, ModifierRequest request) {
        Modifier modifier = modifierRepository.findById(id)
                .orElseThrow(() -> new ModifierNotFoundException(id));
        Ingredient ingredient = ingredientRepository.findById(request.ingredientId())
                .orElseThrow(() -> new IngredientNotFoundException(request.ingredientId()));
        Store store = storeRepository.findById(request.storeId())
                .orElseThrow(() ->  new StoreNotFoundException(request.storeId()));

        modifier.setIngredient(ingredient);
        modifier.setStore(store);
        modifier.setName(request.name());
        modifier.setPriceDelta(request.priceDelta());
        modifier.setIngredientQty(request.ingredientQty());
        modifier.setIsAvailable(request.isAvailable());

        return modifierMapper.toResponse(modifier);
    }

    @Override
    public void deleteModifier(Long id) {
        Modifier modifier = modifierRepository.findById(id)
                .orElseThrow(() -> new ModifierNotFoundException(id));
        modifierRepository.delete(modifier);
    }

    @Override
    public ModifierResponse getModifierById(Long id) {
        return modifierMapper.toResponse(
                modifierRepository.findById(id)
                        .orElseThrow(() -> new ModifierNotFoundException(id))
        );
    }
}
