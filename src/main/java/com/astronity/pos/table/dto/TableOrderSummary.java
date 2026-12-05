package com.astronity.pos.table.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/** the unpaid order seated at a table */
public record TableOrderSummary(
        Long orderId,
        String orderNo,
        Integer guests,
        BigDecimal total,
        LocalDateTime openedAt,
        /** every table of the order; more than one after a merge, the first holds the bill */
        List<Long> tableIds
) {}
