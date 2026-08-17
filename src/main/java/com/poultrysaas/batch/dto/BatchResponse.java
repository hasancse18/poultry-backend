package com.poultrysaas.batch.dto;

import com.poultrysaas.batch.entity.BatchStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public record BatchResponse(
        Long id,
        Long organizationId,
        Long dealerId,
        Long farmerId,
        String farmerName,
        String dealerName,
        String batchNumber,
        LocalDate placementDate,
        long batchAgeDays,
        BigDecimal initialQuantity,
        BigDecimal currentQuantity,
        BigDecimal totalMortality,
        BigDecimal mortalityRate,
        BigDecimal totalFeedConsumed,
        BigDecimal totalMedicineUsage,
        BigDecimal totalVaccineUsage,
        BigDecimal latestAverageWeight,
        LocalDate latestRecordDate,
        BatchStatus status,
        String notes,
        Instant createdAt,
        Instant updatedAt) {
}
