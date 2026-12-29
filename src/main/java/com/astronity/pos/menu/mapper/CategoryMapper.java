package com.astronity.pos.menu.mapper;

import com.astronity.pos.menu.dto.CategoryResponse;
import com.astronity.pos.menu.entity.Category;
import org.springframework.stereotype.Component;

@Component
public class CategoryMapper {
    public CategoryResponse toCategoryResponse(Category category) {
        return  new CategoryResponse(
                category.getId(),
                category.getStore().getId(),
                category.getStore().getName(),
                category.getName(),
                category.getDescription(),
                category.getSortOrder(),
                category.getIsActive()
        );
    }

}
