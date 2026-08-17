package com.poultrysaas.batch.dto;

import com.poultrysaas.batch.entity.BatchStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record BatchUpdateRequest(
        @NotNull(message = "status is required")
        BatchStatus status,

        @Size(max = 1000, message = "notes must be at most 1000 characters")
        String notes) {
}
