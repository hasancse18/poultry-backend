package com.poultrysaas.farmer.dto;

import com.poultrysaas.common.entity.Status;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record FarmerUpdateRequest(
        @NotNull(message = "dealerId is required")
        Long dealerId,

        @NotBlank(message = "name is required")
        @Size(max = 150, message = "name must be at most 150 characters")
        String name,

        @Email(message = "email must be valid")
        @Size(max = 150, message = "email must be at most 150 characters")
        String email,

        @Size(min = 6, message = "newPassword must be at least 6 characters")
        String newPassword,

        @Pattern(regexp = "^[0-9+()\\- ]{5,50}$", message = "phone must be 5-50 valid digits")
        String phone,

        String address,

        @Size(max = 150, message = "village must be at most 150 characters")
        String village,

        @Size(max = 50, message = "nid must be at most 50 characters")
        String nid,

        @NotNull(message = "status is required")
        Status status) {
}
