package com.astronity.pos.customer.dto;
import jakarta.validation.constraints.*;

public record CustomerRequest(
    @NotBlank(message = "Full name is required")
    @Size(min = 3, max = 100, message = "Full name must be between 3 and 100 characters")
    String fullName,

    @NotBlank(message = "Phone is required")
    @Size(min = 9, max = 15, message = "Phone must be between 9 and 15 characters")
    String phone,

    @NotNull(message = "Store ID is required")
    @Min(value = 1, message = "Store ID must be greater than 0")
    Long storeId,

    @Email(message = "Invalid email format")
    String email
) {}
