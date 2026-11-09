package com.astronity.pos.menu.service;

import com.astronity.pos.menu.dto.CategoryRequest;
import com.astronity.pos.menu.dto.CategoryResponse;

public interface CategoryService {
    CategoryResponse createCategory(CategoryRequest request);
    CategoryResponse updateCategory(Long id, CategoryRequest request);
    void deleteCategory(Long id);
    CategoryResponse getCategoryById(Long id);
}
