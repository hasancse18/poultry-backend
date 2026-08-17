package com.poultrysaas.returns.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record ReturnItemRequest(
        @NotNull Long productId,
        @NotNull @DecimalMin("0.01") BigDecimal quantity,
        @DecimalMin("0.00") BigDecimal unitPrice,
        @Size(max = 500) String reason) {
}
