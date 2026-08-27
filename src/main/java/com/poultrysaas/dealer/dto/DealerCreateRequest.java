package com.poultrysaas.dealer.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record DealerCreateRequest(
        @NotBlank(message = "name is required")
        @Size(max = 150, message = "name must be at most 150 characters")
        String name,

        @NotBlank(message = "username is required")
        @Size(min = 3, max = 100, message = "username must be 3-100 characters")
        String username,

        @NotBlank(message = "password is required")
        @Size(min = 6, message = "password must be at least 6 characters")
        String password,

        @Email(message = "email must be valid")
        @Size(max = 150, message = "email must be at most 150 characters")
        String email,

        @Pattern(regexp = "^[0-9+()\\- ]{5,50}$", message = "phone must be 5-50 valid digits")
        String phone,

        String address,

        @Size(max = 50, message = "nid must be at most 50 characters")
        String nid,

        @Size(max = 150, message = "shopName must be at most 150 characters")
        String shopName,

        @NotNull(message = "creditLimit is required")
        @DecimalMin(value = "0.00", message = "creditLimit must not be negative")
        BigDecimal creditLimit) {
}
