package com.poultrysaas.returns.dto;

import java.math.BigDecimal;

public record ReturnItemResponse(
        Long id,
        Long productId,
        String productName,
        BigDecimal quantity,
        BigDecimal unitPrice,
        BigDecimal amount,
        String reason) {
}
