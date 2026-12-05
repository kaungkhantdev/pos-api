package com.astronity.pos.user.dto;

import java.util.List;

public record RoleResponse(
        Long id,
        String name,
        String description,
        /** built-in: can't be renamed or deleted */
        boolean isSystem,
        /** permissions.name, e.g. "void" */
        List<String> permissions,
        /** how many people hold it at this store */
        long staffCount
) {}
