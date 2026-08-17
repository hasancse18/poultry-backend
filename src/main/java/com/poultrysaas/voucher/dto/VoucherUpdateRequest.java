package com.poultrysaas.voucher.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record VoucherUpdateRequest(
        @NotNull(message = "dealerId is required")
        Long dealerId,

        @NotNull(message = "farmerId is required")
        Long farmerId,

        @NotNull(message = "voucherDate is required")
        LocalDate voucherDate,

        @DecimalMin(value = "0.00", message = "discount must not be negative")
        BigDecimal discount,

        @NotEmpty(message = "At least one voucher item is required")
        @Valid
        List<VoucherItemRequest> items) {
}
