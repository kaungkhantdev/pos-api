package com.astronity.pos.store.dto;

import jakarta.validation.constraints.NotBlank;

import java.math.BigDecimal;

public record StoreResponse (
        Long id,
        String name,
        String address,
        String phone,
        String taxId,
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
