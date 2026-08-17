package com.poultrysaas.batch.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;

public record BatchCreateRequest(
        @NotNull(message = "farmerId is required")
        Long farmerId,

        @NotNull(message = "placementDate is required")
        LocalDate placementDate,

        @NotNull(message = "initialQuantity is required")
        @DecimalMin(value = "0.01", message = "initialQuantity must be greater than zero")
        BigDecimal initialQuantity,

        @Size(max = 1000, message = "notes must be at most 1000 characters")
        String notes) {
}
