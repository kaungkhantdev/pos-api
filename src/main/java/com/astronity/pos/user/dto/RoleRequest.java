package com.astronity.pos.user.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record RoleRequest(
        @NotBlank(message = "Name is required")
        @Size(max = 50, message = "Name must be at most 50 characters")
        String name,

        @Size(max = 200, message = "Description must be at most 200 characters")
        String description,

        /** permissions.name values */
        @NotNull(message = "Permissions are required")
        List<@NotBlank String> permissions
) {}
