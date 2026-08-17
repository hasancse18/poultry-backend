package com.poultrysaas.organization.dto;

import com.poultrysaas.organization.entity.OrganizationType;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record OrganizationCreateRequest(
        @NotBlank(message = "name is required")
        @Size(max = 150, message = "name must be at most 150 characters")
        String name,

        @NotBlank(message = "code is required")
        @Pattern(regexp = "^[A-Za-z0-9_-]{2,50}$", message = "code must be 2-50 alphanumeric characters")
        String code,

        OrganizationType type,

        @Size(max = 150, message = "contactName must be at most 150 characters")
        String contactName,

        @Email(message = "contactEmail must be a valid email")
        @Size(max = 150, message = "contactEmail must be at most 150 characters")
        String contactEmail,

        @Size(max = 50, message = "contactPhone must be at most 50 characters")
        String contactPhone,

        String address,

        @Size(max = 100, message = "adminUsername must be at most 100 characters")
        String adminUsername,

        @Size(max = 100, message = "adminPassword must be at most 100 characters")
        String adminPassword,

        @Size(max = 150, message = "adminFullName must be at most 150 characters")
        String adminFullName,

        @Email(message = "adminEmail must be a valid email")
        @Size(max = 150, message = "adminEmail must be at most 150 characters")
        String adminEmail,

        @Size(max = 50, message = "adminPhone must be at most 50 characters")
        String adminPhone,

        @Size(max = 50, message = "dealerPhone must be at most 50 characters")
        String dealerPhone,

        @Size(max = 50, message = "dealerNid must be at most 50 characters")
        String dealerNid,

        @Size(max = 150, message = "dealerShopName must be at most 150 characters")
        String dealerShopName) {
}

