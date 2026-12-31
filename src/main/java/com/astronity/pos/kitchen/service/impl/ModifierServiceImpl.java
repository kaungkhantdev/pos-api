package com.astronity.pos.kitchen.service.impl;

import com.astronity.pos.inventory.entity.Ingredient;
import com.astronity.pos.inventory.exception.IngredientNotFoundException;
import com.astronity.pos.inventory.repository.IngredientRepository;
import com.astronity.pos.kitchen.dto.ModifierRequest;
import com.astronity.pos.kitchen.dto.ModifierResponse;
import com.astronity.pos.kitchen.entity.Modifier;
import com.astronity.pos.kitchen.exception.ModifierInUseException;
import com.astronity.pos.kitchen.exception.ModifierNotFoundException;
import com.astronity.pos.kitchen.mapper.ModifierMapper;
import com.astronity.pos.kitchen.repository.ModifierRepository;
import com.astronity.pos.kitchen.service.ModifierService;
import com.astronity.pos.store.entity.Store;
import com.astronity.pos.store.exception.StoreNotFoundException;
import com.astronity.pos.store.repository.StoreRepository;
import org.springframework.transaction.annotation.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ModifierServiceImpl implements ModifierService {
    private final ModifierRepository modifierRepository;
    private final IngredientRepository ingredientRepository;
    private final StoreRepository storeRepository;
    private final ModifierMapper modifierMapper;

    @Override
    @Transactional
    public ModifierResponse createModifier(ModifierRequest request) {
        Ingredient ingredient = findIngredient(request.storeId(), request.ingredientId());
        Store store = storeRepository.findById(request.storeId())
                .orElseThrow(() ->  new StoreNotFoundException(request.storeId()));

        Modifier modifier = Modifier.builder()
                .ingredient(ingredient)
                .store(store)
                .name(request.name().trim())
                .priceDelta(request.priceDelta())
                // the amount only means something with an ingredient
                .ingredientQty(ingredient == null ? null : request.ingredientQty())
                // @Builder skips the field's "= false", so a missing value would be saved as NULL
                .isAvailable(Boolean.TRUE.equals(request.isAvailable()))
                .build();
        return modifierMapper.toResponse(modifierRepository.save(modifier));
    }

    @Override
    @Transactional
    public ModifierResponse updateModifier(Long id, ModifierRequest request) {
        Modifier modifier = modifierRepository.findById(id)
                .orElseThrow(() -> new ModifierNotFoundException(id));
        Ingredient ingredient = findIngredient(request.storeId(), request.ingredientId());
        Store store = storeRepository.findById(request.storeId())
                .orElseThrow(() ->  new StoreNotFoundException(request.storeId()));

        modifier.setIngredient(ingredient);
        modifier.setStore(store);
        modifier.setName(request.name().trim());
        modifier.setPriceDelta(request.priceDelta());
        modifier.setIngredientQty(ingredient == null ? null : request.ingredientQty());
        modifier.setIsAvailable(Boolean.TRUE.equals(request.isAvailable()));

        return modifierMapper.toResponse(modifier);
    }

    /** null when the modifier uses no ingredient */
    private Ingredient findIngredient(Long storeId, Long id) {
        if (id == null) {
            return null;
        }
        return ingredientRepository.findById(id)
                .filter(i -> i.getStore().getId().equals(storeId))
                .orElseThrow(() -> new IngredientNotFoundException(id));
    }

    @Override
    @Transactional
    public void deleteModifier(Long id) {
        Modifier modifier = modifierRepository.findById(id)
                .orElseThrow(() -> new ModifierNotFoundException(id));
        // order lines keep a foreign key to it; product_modifiers rows are removed by ON DELETE CASCADE
        if (modifierRepository.countOrderItemModifiers(id) > 0) {
            throw new ModifierInUseException(id);
        }
        modifierRepository.delete(modifier);
    }

    @Override
    @Transactional(readOnly = true)
    public ModifierResponse getModifierById(Long id) {
        return modifierMapper.toResponse(
                modifierRepository.findById(id)
                        .orElseThrow(() -> new ModifierNotFoundException(id))
        );
    }

    @Override
    @Transactional(readOnly = true)
    public List<ModifierResponse> getModifiersByStoreId(Long storeId) {
        if (!storeRepository.existsById(storeId)) {
            throw new StoreNotFoundException(storeId);
        }
        return modifierRepository.findByStoreIdOrderByName(storeId).stream()
                .map(modifierMapper::toResponse)
                .toList();
    }
}
