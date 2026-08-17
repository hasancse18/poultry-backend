package com.poultrysaas.inventory.dto;

import com.poultrysaas.inventory.entity.InventoryTransactionType;
import java.math.BigDecimal;
import java.time.Instant;

public record InventoryTransactionResponse(
        Long id,
        Long organizationId,
        Long productId,
        Long inventoryId,
        Long dealerId,
        InventoryTransactionType type,
        BigDecimal quantity,
        BigDecimal unitCost,
        BigDecimal balanceAfter,
        String referenceType,
        Long referenceId,
        Instant transactionDate,
        String remarks,
        Instant createdAt,
        Instant updatedAt) {
}
