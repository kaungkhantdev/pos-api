package com.astronity.pos.kitchen.controller;

import com.astronity.pos.common.response.ApiResponse;
import com.astronity.pos.kitchen.dto.ModifierRequest;
import com.astronity.pos.kitchen.dto.ModifierResponse;
import com.astronity.pos.kitchen.service.ModifierService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping(path = "/api/{version}/modifier", version = "v1")
@RequiredArgsConstructor
public class ModifierController {
    private final ModifierService modifierService;

    /** every modifier of the store, by name (Modifiers tab, "Add modifier" picker) */
    @GetMapping
    public ApiResponse<List<ModifierResponse>> getModifiers(@RequestParam Long storeId)
    {
        return ApiResponse.ok(modifierService.getModifiersByStoreId(storeId));
    }

    @GetMapping("{id}")
    public ApiResponse<ModifierResponse> getModifier(@PathVariable Long id)
    {
        return ApiResponse.ok(modifierService.getModifierById(id));
    }

    @PostMapping
    public ApiResponse<ModifierResponse> createModifier(@Valid @RequestBody ModifierRequest request)
    {
        return ApiResponse.ok(modifierService.createModifier(request));
    }

    @PutMapping("{id}")
    public ApiResponse<ModifierResponse> updateModifier(
            @PathVariable Long id,
            @Valid @RequestBody ModifierRequest request
    )
    {
        return ApiResponse.ok(modifierService.updateModifier(id, request));
    }

    @DeleteMapping("{id}")
    public ApiResponse<Void> deleteModifier(@PathVariable Long id)
    {
        modifierService.deleteModifier(id);
        return ApiResponse.ok();
    }
}
