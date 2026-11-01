package com.astronity.pos.menu.dto;

public record StationResponse (
        Long id,
        Long storeId,
        String storeName,
        String name,
        String type,
        Long printerId,
        String printerName
) {}
