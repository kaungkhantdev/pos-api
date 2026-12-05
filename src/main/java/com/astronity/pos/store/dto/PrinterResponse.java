package com.astronity.pos.store.dto;

import com.astronity.pos.store.enums.PrinterConnection;
import com.astronity.pos.store.enums.PrinterPurpose;

public record PrinterResponse(
        Long id,
        Long storeId,
        String storeName,
        String name,
        PrinterConnection connection,
        PrinterPurpose purpose
) {}
