package com.poultrysaas.voucher.dto;

import com.poultrysaas.voucher.entity.VoucherStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public record VoucherResponse(
        Long id,
        Long organizationId,
        Long dealerId,
        Long farmerId,
        String voucherNumber,
        LocalDate voucherDate,
        BigDecimal subtotal,
        BigDecimal discount,
        BigDecimal totalAmount,
        VoucherStatus status,
        List<VoucherItemResponse> items,
        Instant createdAt,
        Instant updatedAt,
        Long reversalOfId,
        String reversalReason,
        Instant reversedAt,
        String reversedBy) {
}
