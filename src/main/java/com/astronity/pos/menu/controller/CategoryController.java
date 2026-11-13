package com.astronity.pos.menu.controller;

import com.astronity.pos.common.response.ApiResponse;
import com.astronity.pos.menu.dto.CategoryRequest;
import com.astronity.pos.menu.dto.CategoryResponse;
import com.astronity.pos.menu.service.CategoryService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(path = "/api/{version}/category", version = "v1")
@RequiredArgsConstructor
public class CategoryController {
    private final CategoryService categoryService;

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
}
