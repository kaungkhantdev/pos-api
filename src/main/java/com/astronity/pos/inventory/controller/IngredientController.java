package com.astronity.pos.inventory.controller;

import com.astronity.pos.common.response.ApiResponse;
import com.astronity.pos.inventory.dto.CreateIngredientRequest;
import com.astronity.pos.inventory.dto.IngredientOptionResponse;
import com.astronity.pos.inventory.dto.IngredientResponse;
import com.astronity.pos.inventory.dto.UpdateIngredientRequest;
import com.astronity.pos.inventory.service.IngredientService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping(path = "/api/{version}/ingredient", version = "v1")
@RequiredArgsConstructor
public class IngredientController {
    private final IngredientService ingredientService;

    @GetMapping
    @PreAuthorize("@permissions.has(#storeId, 'inventory')")
    public ApiResponse<List<IngredientResponse>> getIngredients(
            @RequestParam Long storeId,
            @ParameterObject
            @PageableDefault(size = 20, sort = "name") Pageable pageable
    )
    {
        return ApiResponse.ok(ingredientService.getIngredientsByStoreId(storeId, pageable));
    }

    @GetMapping("/{id}")
    @PreAuthorize("@permissions.hasFor('ingredient', #id, 'inventory')")
    public ApiResponse<IngredientResponse> getIngredient(@PathVariable Long id)
    {
        return ApiResponse.ok(ingredientService.getIngredientById(id));
    }

    @PostMapping
    @PreAuthorize("@permissions.has(#request.storeId(), 'inventory')")
    public ApiResponse<IngredientResponse> createIngredient(
            @Valid @RequestBody CreateIngredientRequest request,
            @AuthenticationPrincipal Jwt jwt
    )
    {
        return ApiResponse.ok(ingredientService.createIngredient(request, jwt.getSubject()));
    }

    @PutMapping("/{id}")
    @PreAuthorize("@permissions.hasFor('ingredient', #id, 'inventory')")
    public ApiResponse<IngredientResponse> updateIngredient(
            @PathVariable Long id,
            @Valid @RequestBody UpdateIngredientRequest request
    )
    {
        return ApiResponse.ok(ingredientService.updateIngredient(id, request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("@permissions.hasFor('ingredient', #id, 'inventory')")
    public ApiResponse<Void> deleteIngredient(@PathVariable Long id)
    {
        ingredientService.deleteIngredient(id);
        return ApiResponse.ok();
    }

    @GetMapping("/options")
    @PreAuthorize("@permissions.memberOf(#storeId)")
    public ApiResponse<List<IngredientOptionResponse>> getIngredientOptionsByStoreId(@RequestParam("storeId") Long storeId)
    {
        return ApiResponse.ok(ingredientService.getIngredientOptionsByStoreId(storeId));
    }
}
