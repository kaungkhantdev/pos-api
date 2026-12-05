package com.astronity.pos.store.dto;

import com.astronity.pos.store.enums.PrinterConnection;
import com.astronity.pos.store.enums.PrinterPurpose;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record PrinterRequest(
        @NotNull(message = "Store Id is required")
        Long storeId,

        @NotBlank(message = "Name is required.")
        String name,

        PrinterConnection connection,
        PrinterPurpose purpose
) {}
