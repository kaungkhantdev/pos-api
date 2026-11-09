package com.astronity.pos.menu.dto;

import java.math.BigDecimal;

public record ProductResponse(
        Long id,
        Long storeId,
        String storeName,
        Long categoryId,
        String categoryName,
        Long stationId,
        String stationName,
        String sku,
        String barcode,
        String name,
        String description,
        BigDecimal price,
        String imageUrl,
        Boolean isAvailable,
        Boolean isFavorite,
        Boolean trackStock,
        Integer stockQty
) {}