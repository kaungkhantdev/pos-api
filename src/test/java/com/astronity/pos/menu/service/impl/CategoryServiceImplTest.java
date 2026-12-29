package com.astronity.pos.menu.service.impl;

import com.astronity.pos.menu.dto.CategoryRequest;
import com.astronity.pos.menu.dto.CategoryResponse;
import com.astronity.pos.menu.entity.Category;
import com.astronity.pos.menu.exception.CategoryNotFoundException;
import com.astronity.pos.menu.mapper.CategoryMapper;
import com.astronity.pos.menu.repository.CategoryRepository;
import com.astronity.pos.store.entity.Store;
import com.astronity.pos.store.exception.StoreNotFoundException;
import com.astronity.pos.store.repository.StoreRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class CategoryServiceImplTest {
    @Mock
    private CategoryRepository categoryRepository;
    @Mock
    private StoreRepository storeRepository;
    private CategoryServiceImpl categoryService;
    private CategoryMapper categoryMapper;
    private Category category;
    private Store store;
    private CategoryRequest categoryRequest;

    @BeforeEach
    public void setUp() {
        categoryMapper = new CategoryMapper();
        categoryService = new CategoryServiceImpl(
                categoryRepository,
                storeRepository,
                categoryMapper
        );
        category = activeCategory();
        store = activeStore();
        categoryRequest = activeCategoryRequest();
    }

    @Test
    public void createCategory_successCreation()
    {
        // Arrange
        when(storeRepository.findById(1L)).thenReturn(Optional.of(store));
        when(categoryRepository.save(any(Category.class)))
            .thenAnswer(invocation -> invocation.getArgument(0));

        // Act
        CategoryResponse result = categoryService.createCategory(categoryRequest);

        // Assert
        ArgumentCaptor<Category> captor = ArgumentCaptor.forClass(Category.class);
        verify(categoryRepository).save(captor.capture());
        Category savedCategory = captor.getValue();

        assertEquals(categoryRequest.name(), savedCategory.getName());
        assertEquals(categoryRequest.description(), savedCategory.getDescription());
        assertEquals(categoryRequest.sortOrder(), savedCategory.getSortOrder());
        assertEquals(categoryRequest.isActive(), savedCategory.getIsActive());
        assertSame(store, savedCategory.getStore());
    }

    @Test
    public void createCategory_failNotFoundStore()
    {
        when(storeRepository.findById(1L)).thenReturn(Optional.empty());
        assertThrows(
                StoreNotFoundException.class,
                () -> categoryService.createCategory(categoryRequest)
        );
    }

    @Test
    public void updateCategory_successUpdate()
    {
        Category existingCategory = activeCategory();
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(existingCategory));
        when(storeRepository.findById(1L)).thenReturn(Optional.of(store));

        CategoryResponse result = categoryService.updateCategory(1L, categoryRequest);

        assertEquals(categoryRequest.name(), existingCategory.getName());
        assertEquals(categoryRequest.description(), existingCategory.getDescription());
        assertEquals(categoryRequest.sortOrder(), existingCategory.getSortOrder());
        assertEquals(categoryRequest.isActive(), existingCategory.getIsActive());
        assertSame(store, existingCategory.getStore());
    }

    @Test
    public void updateCategory_failNotFoundStore()
    {
        Category existingCategory = activeCategory();
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(existingCategory));
        when(storeRepository.findById(1L)).thenReturn(Optional.empty());
        assertThrows(
                StoreNotFoundException.class,
                () -> categoryService.updateCategory(1L, categoryRequest)
        );
    }

    @Test
    public void updateCategory_failNotFoundCategory()
    {
        when(categoryRepository.findById(1L)).thenReturn(Optional.empty());
        assertThrows(
                CategoryNotFoundException.class,
                () -> categoryService.updateCategory(1L, categoryRequest)
        );
    }

    @Test
    public void deleteCategory_successDelete()
    {
        Category existingCategory = activeCategory();
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(existingCategory));
        categoryService.deleteCategory(1L);
        verify(categoryRepository).delete(existingCategory);
    }

    @Test
    public void deleteCategory_failNotFoundCategory()
    {
        when(categoryRepository.findById(1L)).thenReturn(Optional.empty());
        assertThrows(
                CategoryNotFoundException.class,
                () -> categoryService.deleteCategory(1L)
        );
    }

    private Category activeCategory()
    {
        return Category.builder().id(1L).name("Active").build();
    }

    private Store activeStore()
    {
        return Store.builder().id(1L).name("Active").build();
    }

    private CategoryRequest activeCategoryRequest()
    {
        return new CategoryRequest(
                1L,
                "Active Category",
                "Description",
                2,
                true
        );
    }

    @Test
    public void getCategories_passesSearchAsLikePatternAndStatus()
    {
        Pageable pageable = PageRequest.of(1, 20);
        categoryService.getCategories(1L, "  SuShi ", false, pageable);
        verify(categoryRepository).findListByStoreId(1L, "%sushi%", false, pageable);
    }

    @Test
    public void getCategories_noFiltersWhenSearchBlankAndStatusMissing()
    {
        Pageable pageable = PageRequest.of(0, 20);
        categoryService.getCategories(1L, "   ", null, pageable);
        verify(categoryRepository).findListByStoreId(1L, null, null, pageable);
    }

    @Test
    public void toNamePattern_matchesWildcardsLiterally()
    {
        assertNull(CategoryServiceImpl.toNamePattern(null));
        assertNull(CategoryServiceImpl.toNamePattern(""));
        assertEquals("%50\\% off%", CategoryServiceImpl.toNamePattern("50% OFF"));
        assertEquals("%set\\_a%", CategoryServiceImpl.toNamePattern("Set_A"));
        assertEquals("%a\\\\b%", CategoryServiceImpl.toNamePattern("a\\b"));
    }

}
