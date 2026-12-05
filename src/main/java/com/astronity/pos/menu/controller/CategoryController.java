package com.astronity.pos.menu.controller;

import com.astronity.pos.common.response.ApiResponse;
import com.astronity.pos.menu.dto.CategoryListResponse;
import com.astronity.pos.menu.dto.CategoryOptionResponse;
import com.astronity.pos.menu.dto.CategoryRequest;
import com.astronity.pos.menu.dto.CategoryResponse;
import com.astronity.pos.menu.service.CategoryService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.repository.query.Param;
import org.springframework.data.web.PageableDefault;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping(path = "/api/{version}/category", version = "v1")
@RequiredArgsConstructor
public class CategoryController {
    private final CategoryService categoryService;

    @GetMapping
    public ApiResponse<List<CategoryListResponse>> getCategories(
            @RequestParam Long storeId,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Boolean active,
            @ParameterObject
            @PageableDefault(size = 20, sort = "name") Pageable pageable
    )
    {
        return ApiResponse.ok(categoryService.getCategories(storeId, search, active, pageable));
    }

    @PostMapping
    public ApiResponse<CategoryResponse> createCategory(@Valid @RequestBody CategoryRequest request)
    {
        return ApiResponse.ok(categoryService.createCategory(request));
    }

    @GetMapping("{id}")
    public ApiResponse<CategoryResponse> getCategory(@PathVariable Long id)
    {
        return ApiResponse.ok(categoryService.getCategoryById(id));
    }

    @PutMapping("{id}")
    public ApiResponse<CategoryResponse> updateCategory(
            @PathVariable Long id,
            @Valid @RequestBody CategoryRequest request
    )
    {
        return ApiResponse.ok(categoryService.updateCategory(id, request));
    }

    @DeleteMapping("{id}")
    public ApiResponse<Void> deleteCategory(@PathVariable Long id)
    {
        categoryService.deleteCategory(id);
        return ApiResponse.ok();
    }

    @GetMapping("/options")
    public ApiResponse<List<CategoryOptionResponse>> getCategoryOptions(
            @RequestParam("storeId") Long storeId
    ) {
        return ApiResponse.ok(categoryService.getCategoryOptionByStoreId(storeId));
    }
}
