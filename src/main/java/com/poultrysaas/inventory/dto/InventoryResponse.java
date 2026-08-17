package com.poultrysaas.inventory.dto;

import com.poultrysaas.inventory.entity.StockPoint;
import java.math.BigDecimal;
import java.time.Instant;

public record InventoryResponse(
        Long id,
        Long organizationId,
        Long productId,
        StockPoint stockPoint,
        Long dealerId,
        BigDecimal quantity,
        Long version,
        Instant createdAt,
        Instant updatedAt) {
}
