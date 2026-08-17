package com.poultrysaas.payment.dto;

import com.poultrysaas.payment.entity.PaymentMethod;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;

public record PaymentCreateRequest(
        @NotNull Long dealerId,
        @NotNull @DecimalMin("0.01") BigDecimal amount,
        @NotNull PaymentMethod paymentMethod,
        @Size(max = 100) String referenceNumber,
        @NotNull LocalDate paymentDate,
        @Size(max = 1000) String notes) {
}
