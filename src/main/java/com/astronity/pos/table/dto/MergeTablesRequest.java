package com.astronity.pos.table.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

/** the first table keeps the bill; the others' items move onto it */
public record MergeTablesRequest(
        @NotNull(message = "Tables are required")
        @Size(min = 2, message = "Pick at least 2 tables to merge")
        List<@NotNull Long> tableIds
) {}
