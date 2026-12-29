package com.astronity.pos.menu.service;

import com.astronity.pos.menu.dto.CategoryListResponse;
import com.astronity.pos.menu.dto.CategoryOptionResponse;
import com.astronity.pos.menu.dto.CategoryRequest;
import com.astronity.pos.menu.dto.CategoryResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface CategoryService {
    CategoryResponse createCategory(CategoryRequest request);
    CategoryResponse updateCategory(Long id, CategoryRequest request);
    void deleteCategory(Long id);
    CategoryResponse getCategoryById(Long id);
    List<CategoryOptionResponse> getCategoryOptionByStoreId(Long storeId);
    /**
     * @param search part of the name, any case; null or blank = no filter
     * @param active true / false to filter by status; null = both
     */
    Page<CategoryListResponse> getCategories(Long storeId, String search, Boolean active, Pageable pageable);
}
