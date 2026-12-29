package com.astronity.pos.kitchen.dto;

public record StationResponse (
        Long id,
        Long storeId,
        String storeName,
        String name,
        String type,
        Long printerId,
        String printerName
) {}
