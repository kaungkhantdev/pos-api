package com.astronity.pos.kitchen.service;

import com.astronity.pos.kitchen.dto.ModifierRequest;
import com.astronity.pos.kitchen.dto.ModifierResponse;

import java.util.List;

public interface ModifierService {
    ModifierResponse createModifier(ModifierRequest request);
    ModifierResponse updateModifier(Long id, ModifierRequest request);
    void deleteModifier(Long id);
    ModifierResponse getModifierById(Long id);
    /** every modifier of the store, by name (the Modifiers tab and the item form's picker) */
    List<ModifierResponse> getModifiersByStoreId(Long storeId);
}
