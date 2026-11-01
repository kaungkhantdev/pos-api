package com.astronity.pos.menu.dto;

public record CategoryResponse(
        Long id,
        Long storeId,
        String storeName,
        String name,
        String description,
        Integer sortOrder,
        Boolean isActive
) {}
