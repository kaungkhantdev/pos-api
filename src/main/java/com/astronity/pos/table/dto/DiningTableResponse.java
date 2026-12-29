package com.astronity.pos.table.dto;

import com.astronity.pos.table.enums.DiningTableStatus;
import com.astronity.pos.table.enums.TableSection;

import java.time.LocalDateTime;

public record DiningTableResponse(
        Long id,
        Long storeId,
        String name,
        TableSection section,
        int seats,
        DiningTableStatus status,
        LocalDateTime reservedFor,
        Long reservedCustomerId,
        String reservedCustomerName,
        Integer posX,
        Integer posY,
        /** null when nobody is seated */
        TableOrderSummary openOrder
) {}
