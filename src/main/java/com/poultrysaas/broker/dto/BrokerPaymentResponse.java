package com.poultrysaas.broker.dto;

import com.poultrysaas.broker.entity.BrokerPaymentStatus;
import com.poultrysaas.payment.entity.PaymentMethod;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public record BrokerPaymentResponse(
        Long id,
        Long organizationId,
        Long brokerId,
        Long dealerId,
        BigDecimal amount,
        PaymentMethod paymentMethod,
        String referenceNumber,
        LocalDate paymentDate,
        String notes,
        Instant createdAt,
        BrokerPaymentStatus status,
        Long reversalOfId,
        String reversalReason,
        Instant reversedAt,
        String reversedBy) {
}
