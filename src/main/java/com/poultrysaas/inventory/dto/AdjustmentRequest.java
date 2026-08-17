package com.poultrysaas.inventory.dto;

import com.poultrysaas.inventory.entity.StockPoint;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record AdjustmentRequest(
        @NotNull(message = "productId is required")
        Long productId,

        @NotNull(message = "quantity is required")
        BigDecimal quantity,

        StockPoint stockPoint,

        Long dealerId,

        @Size(max = 500, message = "reason must be at most 500 characters")
        String reason,

        @Size(max = 1000, message = "remarks must be at most 1000 characters")
        String remarks) {
}
