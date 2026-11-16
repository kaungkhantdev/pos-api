package com.astronity.pos.store.dto;

import jakarta.validation.constraints.NotBlank;

import java.math.BigDecimal;

public record StoreRequest (
        @NotBlank(message = "Name is required")
        String name,

        String address,

        @NotBlank(message = "Phone is required")
        String phone,

        String taxId,

        @NotBlank(message = "Currency is required")
        String currency,

        BigDecimal taxRate,
        Boolean pricesIncludeTax,
        String receiptHeader,
        String receiptFooter,
        String paperSize,
        Integer receiptCopies,
        Boolean autoPrintTicket,
        Boolean autoPrintReceipt,
        Boolean openDrawerOnCash
) {}
