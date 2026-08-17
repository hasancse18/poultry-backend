package com.poultrysaas.inventory.dto;

import com.poultrysaas.inventory.entity.StockPoint;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record ReturnRequest(
        @NotNull(message = "productId is required")
        Long productId,

        @NotNull(message = "quantity is required")
        @DecimalMin(value = "0.01", message = "quantity must be greater than zero")
        BigDecimal quantity,

        StockPoint stockPoint,

        Long dealerId,

        @Size(max = 1000, message = "remarks must be at most 1000 characters")
        String remarks) {
}
