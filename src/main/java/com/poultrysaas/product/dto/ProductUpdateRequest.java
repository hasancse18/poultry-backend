package com.poultrysaas.product.dto;

import com.poultrysaas.common.entity.Status;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record ProductUpdateRequest(
        @NotNull(message = "categoryId is required")
        Long categoryId,

        @NotBlank(message = "name is required")
        @Size(max = 150, message = "name must be at most 150 characters")
        String name,

        @NotBlank(message = "sku is required")
        @Size(max = 100, message = "sku must be at most 100 characters")
        @Pattern(regexp = "^[A-Za-z0-9_-]{1,100}$", message = "sku must be 1-100 alphanumeric, underscore or dash")
        String sku,

        @Size(max = 50, message = "unit must be at most 50 characters")
        String unit,

        @NotNull(message = "purchasePrice is required")
        @DecimalMin(value = "0.00", message = "purchasePrice must not be negative")
        BigDecimal purchasePrice,

        @NotNull(message = "sellingPrice is required")
        @DecimalMin(value = "0.00", message = "sellingPrice must not be negative")
        BigDecimal sellingPrice,

        @NotNull(message = "status is required")
        Status status) {
}
