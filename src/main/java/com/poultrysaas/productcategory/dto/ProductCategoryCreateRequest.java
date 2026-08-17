package com.poultrysaas.productcategory.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ProductCategoryCreateRequest(
        @NotBlank(message = "name is required")
        @Size(max = 100, message = "name must be at most 100 characters")
        String name,

        @Size(max = 50, message = "code must be at most 50 characters")
        @Pattern(regexp = "^[A-Za-z0-9_\\-]{1,50}$", message = "code must be 1-50 alphanumeric, underscore or dash")
        String code) {
}
