package com.poultrysaas.batch.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record BatchSummary(
        String farmerName,
        String dealerName,
        long batchAgeDays,
        BigDecimal totalMortality,
        BigDecimal mortalityRate,
        BigDecimal totalFeedConsumed,
        BigDecimal totalMedicineUsage,
        BigDecimal totalVaccineUsage,
        BigDecimal latestAverageWeight,
        LocalDate latestRecordDate) {
}
