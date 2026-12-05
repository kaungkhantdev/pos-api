package com.astronity.pos.customer.dto;

import jakarta.validation.constraints.*;

public record CustomerRequest(
    @NotBlank(message = "Full name is required")
    @Size(min = 2, max = 100, message = "Full name must be between 2 and 100 characters")
    String fullName,

    // Thai numbers: 02-123-4567, 081-234-5678 (dashes optional)
    @NotBlank(message = "Phone is required")
    @Pattern(regexp = "^0\\d{1,2}-?\\d{3}-?\\d{3,4}$", message = "Use a phone number like 081-234-5678")
    String phone,

    @NotNull(message = "Store ID is required")
    @Min(value = 1, message = "Store ID must be greater than 0")
    Long storeId,

    @Email(message = "Invalid email format")
    @Size(max = 120, message = "Email must be at most 120 characters")
    String email
) {}
