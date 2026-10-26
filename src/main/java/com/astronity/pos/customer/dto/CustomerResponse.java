package com.astronity.pos.customer.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record CustomerResponse(
        String fullName,
        String phone,
        String email,
        BigDecimal totalSpent,
        LocalDateTime lastVisitAt
) {}
