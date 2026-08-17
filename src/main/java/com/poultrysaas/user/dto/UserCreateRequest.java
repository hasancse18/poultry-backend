package com.poultrysaas.user.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.Set;

public record UserCreateRequest(
        @NotBlank(message = "username is required")
        @Pattern(regexp = "^[a-zA-Z0-9._-]{3,100}$", message = "username must be 3-100 characters: letters, digits, dot, dash or underscore")
        String username,

        @NotBlank(message = "password is required")
        @Size(min = 8, max = 100, message = "password must be between 8 and 100 characters")
        String password,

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

        Long dealerId,

        Long farmerId) {
}
