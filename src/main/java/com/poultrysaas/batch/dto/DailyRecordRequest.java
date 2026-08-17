package com.poultrysaas.batch.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;

public record DailyRecordRequest(
        @NotNull(message = "recordDate is required")
        LocalDate recordDate,

        @DecimalMin(value = "0.00", message = "mortality must not be negative")
        BigDecimal mortality,

        @DecimalMin(value = "0.00", message = "feedRequired must not be negative")
        BigDecimal feedRequired,

        @DecimalMin(value = "0.00", message = "feedConsumed must not be negative")
        BigDecimal feedConsumed,

        @DecimalMin(value = "0.00", message = "medicineUsage must not be negative")
        BigDecimal medicineUsage,

        @DecimalMin(value = "0.00", message = "vaccineUsage must not be negative")
        BigDecimal vaccineUsage,

        @DecimalMin(value = "0.00", message = "averageWeight must not be negative")
        BigDecimal averageWeight,

        @Size(max = 1000, message = "notes must be at most 1000 characters")
        String notes) {
}
