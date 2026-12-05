package com.astronity.pos.menu.service.impl;

import com.astronity.pos.menu.dto.CategoryListResponse;
import com.astronity.pos.menu.dto.CategoryOptionResponse;
import com.astronity.pos.menu.dto.CategoryRequest;
import com.astronity.pos.menu.dto.CategoryResponse;
import com.astronity.pos.menu.entity.Category;
import com.astronity.pos.menu.exception.CategoryNotFoundException;
import com.astronity.pos.menu.mapper.CategoryMapper;
import com.astronity.pos.menu.repository.CategoryRepository;
import com.astronity.pos.menu.service.CategoryService;
import com.astronity.pos.store.entity.Store;
import com.astronity.pos.store.exception.StoreNotFoundException;
import com.astronity.pos.store.repository.StoreRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class CategoryServiceImpl implements CategoryService {
    private final CategoryRepository categoryRepository;
    private final StoreRepository storeRepository;
    private final CategoryMapper categoryMapper;

    @Override
    public CategoryResponse createCategory(CategoryRequest request)
    {
        Store store = storeRepository.findById(request.storeId())
                .orElseThrow(() -> new StoreNotFoundException(request.storeId()));
        Category category = Category.builder()
                .name(request.name())
                .description(request.description())
                .store(store)
                .sortOrder(request.sortOrder())
                .isActive(request.isActive())
                .build();
        return categoryMapper.toCategoryResponse(categoryRepository.save(category));
    }

    @Override
    @Transactional
    public CategoryResponse updateCategory(Long id, CategoryRequest request)
    {
        Category existingCategory = categoryRepository.findById(id)
                .orElseThrow(() -> new CategoryNotFoundException(id));
        Store store = storeRepository.findById(request.storeId())
                .orElseThrow(() -> new StoreNotFoundException(request.storeId()));
        existingCategory.setName(request.name());
        existingCategory.setDescription(request.description());
        existingCategory.setStore(store);
        existingCategory.setSortOrder(request.sortOrder());
        existingCategory.setIsActive(request.isActive());

        return categoryMapper.toCategoryResponse(existingCategory);
    }

    @Override
    public void deleteCategory(Long id) {
        Category category = categoryRepository.findById(id)
                .orElseThrow(() -> new CategoryNotFoundException(id));
        categoryRepository.delete(category);
    }

    @Override
    public CategoryResponse getCategoryById(Long id)
    {
        return categoryMapper.toCategoryResponse(
                categoryRepository.findById(id).orElseThrow(() -> new CategoryNotFoundException(id))
        );
    }

    @Override
    public Page<CategoryListResponse> getCategories(Long storeId, String search, Boolean active, Pageable pageable) {
        return categoryRepository.findListByStoreId(storeId, toNamePattern(search), active, pageable);
    }

    @Override
    public List<CategoryOptionResponse> getCategoryOptionByStoreId(Long storeId)
    {
        return categoryRepository.findOptionsByStoreId(storeId);
    }

    /** "Sushi_1" → "%sushi\_1%"; % and _ in the search are matched literally */
    static String toNamePattern(String search) {
        if (search == null || search.isBlank()) {
            return null;
        }
        String escaped = search.trim().toLowerCase(Locale.ROOT)
                .replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");
        return "%" + escaped + "%";
    }
}
