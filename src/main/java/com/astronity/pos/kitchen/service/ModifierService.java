package com.astronity.pos.kitchen.service;

import com.astronity.pos.kitchen.dto.ModifierRequest;
import com.astronity.pos.kitchen.dto.ModifierResponse;

public interface ModifierService {
    ModifierResponse createModifier(ModifierRequest request);
    ModifierResponse updateModifier(Long id, ModifierRequest request);
    void deleteModifier(Long id);
    ModifierResponse getModifierById(Long id);
}
