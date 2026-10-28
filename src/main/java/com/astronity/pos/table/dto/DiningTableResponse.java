package com.astronity.pos.table.dto;

import com.astronity.pos.table.enums.DiningTableStatus;

import java.time.LocalDateTime;

public record DiningTableResponse(
        Long id,
        Long storeId,
        String storeName,
        String name,
        String section,
        String seat,
        DiningTableStatus status,
        LocalDateTime reservedFor,
        Integer posX,
        Integer posxY
) {}
