package com.poultrysaas.organization.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record OrganizationUpdateRequest(
        @NotBlank(message = "name is required")
        @Size(max = 150, message = "name must be at most 150 characters")
        String name,

        @NotBlank(message = "code is required")
        @Pattern(regexp = "^[A-Za-z0-9_-]{2,50}$", message = "code must be 2-50 alphanumeric characters")
        String code,

        @Size(max = 150, message = "contactName must be at most 150 characters")
        String contactName,

        @Email(message = "contactEmail must be a valid email")
        @Size(max = 150, message = "contactEmail must be at most 150 characters")
        String contactEmail,

        @Size(max = 50, message = "contactPhone must be at most 50 characters")
        String contactPhone,

        String address) {
}
