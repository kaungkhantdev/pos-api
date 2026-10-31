package com.astronity.pos.inventory.controller;

import com.astronity.pos.common.response.ApiResponse;
import com.astronity.pos.inventory.dto.IngredientRequest;
import com.astronity.pos.inventory.dto.IngredientResponse;
import com.astronity.pos.inventory.service.IngredientService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(path = "/api/{version}/ingredients", version = "v1")
@RequiredArgsConstructor
public class IngredientController {
    private final IngredientService ingredientService;

    @GetMapping("/{id}")
    public ApiResponse<IngredientResponse> getIngredient(@PathVariable Long id)
    {
        return ApiResponse.ok(ingredientService.getIngredientById(id));
    }

    @PostMapping
    public ApiResponse<IngredientResponse> createIngredient(@Valid @RequestBody IngredientRequest request)
    {
        return ApiResponse.ok(ingredientService.createIngredient(request));
    }

    @PutMapping("/{id}")
    public ApiResponse<IngredientResponse> updateIngredient(
            @PathVariable Long id,
            @Valid @RequestBody IngredientRequest request
    )
    {
        return ApiResponse.ok(ingredientService.createIngredient(request));
    }
}
