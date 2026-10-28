package com.astronity.pos.customer.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record CustomerResponse(
        Long id,
        Long storeId,
        String storeName,
        String fullName,
        String phone,
        String email,
        BigDecimal totalSpent,
        LocalDateTime lastVisitAt
) {}
