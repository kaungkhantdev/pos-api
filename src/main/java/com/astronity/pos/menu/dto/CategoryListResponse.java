package com.astronity.pos.menu.dto;

import java.time.LocalDateTime;

public record CategoryListResponse (
        Long id,
        Long storeId,
        String storeName,
        String name,
        String description,
        Integer sortOrder,
        Boolean isActive,
        Integer itemCount,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {}
