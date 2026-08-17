package com.poultrysaas.voucher.dto;

import com.poultrysaas.voucher.entity.VoucherStatus;
import java.math.BigDecimal;
import java.time.LocalDate;

public record VoucherItemResponse(
        Long id,
        Long productId,
        BigDecimal quantity,
        BigDecimal unitPrice,
        BigDecimal amount) {
}
