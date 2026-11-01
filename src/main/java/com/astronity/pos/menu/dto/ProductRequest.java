package com.astronity.pos.menu.dto;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public record ProductRequest(
        @NotNull(message = "Store Id is required.")
        @Min(value = 1, message = "Store ID must be greater than 0")
        Long storeId,

        @NotNull(message = "Category Id is required.")
        @Min(value = 1, message = "Category ID must be greater than 0")
        Long categoryId,

        @NotNull(message = "Station Id is required.")
        @Min(value = 1, message = "Station ID must be greater than 0")
        Long stationId,

        String sku,
        String barcode,

        @NotBlank(message = "Name is required")
        @Size(min = 3, max = 255, message = "Name must be between min 3 and max 255.")
        String name,

        String description,

        @NotNull(message = "Price is required")
        @DecimalMin(value = "0.01", message = "Price must be greater than 0")
        @Digits(integer = 10, fraction = 2, message = "Price must have up to 10 integer digits and 2 decimal places")
        BigDecimal price,

        @NotBlank(message = "Image url is required")
        String imageUrl,

        Boolean isAvailable,
        Boolean isFavorite,
        Boolean trackStock,

        @NotNull(message = "Stock quantity is required")
        @Min(value = 0, message = "Stock quantity cannot be negative")
        Integer stockQty
) {}
