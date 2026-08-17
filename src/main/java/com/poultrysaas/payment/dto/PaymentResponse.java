package com.poultrysaas.payment.dto;

import com.poultrysaas.payment.entity.PaymentMethod;
import com.poultrysaas.payment.entity.PaymentStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public record PaymentResponse(
        Long id,
        Long organizationId,
        Long farmerId,
        Long dealerId,
        BigDecimal amount,
        PaymentMethod paymentMethod,
        String referenceNumber,
        LocalDate paymentDate,
        String notes,
        PaymentStatus status,
        Instant createdAt,
        Long reversalOfId,
        String reversalReason,
        Instant reversedAt,
        String reversedBy) {
}
