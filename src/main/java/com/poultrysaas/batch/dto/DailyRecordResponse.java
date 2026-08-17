package com.poultrysaas.batch.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public record DailyRecordResponse(
        Long id,
        Long organizationId,
        Long batchId,
        LocalDate recordDate,
        BigDecimal mortality,
        BigDecimal feedRequired,
        BigDecimal feedConsumed,
        BigDecimal medicineUsage,
        BigDecimal vaccineUsage,
        BigDecimal averageWeight,
        String notes,
        Instant createdAt,
        Instant updatedAt) {
}
