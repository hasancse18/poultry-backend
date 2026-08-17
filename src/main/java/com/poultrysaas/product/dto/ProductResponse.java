package com.poultrysaas.product.dto;

import com.poultrysaas.common.entity.Status;
import java.math.BigDecimal;
import java.time.Instant;

public record ProductResponse(
        Long id,
        Long organizationId,
        Long categoryId,
        String name,
        String sku,
        String unit,
        BigDecimal purchasePrice,
        BigDecimal sellingPrice,
        Status status,
        Instant createdAt,
        Instant updatedAt) {
}
