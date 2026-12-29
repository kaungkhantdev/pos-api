package com.astronity.pos.user.dto;

import jakarta.validation.constraints.*;

/**
 * Add (POST, with a password) or edit (PUT, password ignored) a staff member at a store.
 * The Staff screen gives each person one role per store.
 */
public record StaffRequest(
        @NotNull(message = "Store ID is required")
        @Min(value = 1, message = "Store ID must be greater than 0")
        Long storeId,

        @NotBlank(message = "Name is required")
        @Size(max = 100, message = "Name must be at most 100 characters")
        String name,

        @NotBlank(message = "Username is required")
        @Pattern(regexp = "^[a-z0-9._-]{3,30}$", message = "Use 3–30 lowercase letters, numbers, dots, dashes or underscores")
        String username,

        @NotBlank(message = "Email is required")
        @Email(message = "Invalid email format")
        @Size(max = 255, message = "Email must be at most 255 characters")
        String email,

        @NotNull(message = "Role is required")
        @Min(value = 1, message = "Role id must be greater than 0")
        Long roleId,

        /** new staff only: their temporary password */
        @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d).{8,72}$", message = "At least 8 characters with a letter and a number")
        String password
) {}
