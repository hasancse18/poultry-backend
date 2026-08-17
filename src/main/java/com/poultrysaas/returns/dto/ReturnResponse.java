package com.poultrysaas.returns.dto;

import com.poultrysaas.returns.entity.ReturnStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public record ReturnResponse(
        Long id,
        Long organizationId,
        Long farmerId,
        String farmerName,
        Long dealerId,
        String dealerName,
        String returnNumber,
        ReturnStatus status,
        LocalDate returnDate,
        List<ReturnItemResponse> items,
        BigDecimal totalAmount,
        String notes,
        Instant createdAt,
        Instant updatedAt,
        Long reversalOfId,
        String reversalReason,
        Instant reversedAt,
        String reversedBy) {
}
