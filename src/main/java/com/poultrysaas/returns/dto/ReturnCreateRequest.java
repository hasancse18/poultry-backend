package com.poultrysaas.returns.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.List;

public record ReturnCreateRequest(
        Long farmerId,
        @NotNull LocalDate returnDate,
        @Size(max = 1000) String notes,
        @NotEmpty @Valid List<ReturnItemRequest> items) {
}
