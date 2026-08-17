package com.poultrysaas.user.dto;

import com.poultrysaas.common.entity.Status;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import java.util.Set;

public record UserUpdateRequest(
        @NotBlank(message = "fullName is required")
        @Size(max = 150, message = "fullName must be at most 150 characters")
        String fullName,

        @Email(message = "email must be a valid email")
        @Size(max = 150, message = "email must be at most 150 characters")
        String email,

        @Size(max = 50, message = "phone must be at most 50 characters")
        String phone,

        @NotEmpty(message = "at least one role is required")
        Set<@NotBlank String> roles,

        Status status) {
}
