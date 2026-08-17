package com.poultrysaas.payment.mapper;

import com.poultrysaas.payment.dto.PaymentResponse;
import com.poultrysaas.payment.entity.Payment;
import org.springframework.stereotype.Component;

@Component
public class PaymentMapper {

    public PaymentResponse toResponse(Payment payment) {
        return new PaymentResponse(
                payment.getId(),
                payment.getOrganizationId(),
                payment.getFarmerId(),
                payment.getDealerId(),
                payment.getAmount(),
                payment.getPaymentMethod(),
                payment.getReferenceNumber(),
                payment.getPaymentDate(),
                payment.getNotes(),
                payment.getStatus(),
                payment.getCreatedAt(),
                payment.getReversalOfId(),
                payment.getReversalReason(),
                payment.getReversedAt(),
                payment.getReversedBy());
    }
}
