package com.poultrysaas.broker.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

public record BrokerSaleItemRequest(
        @NotNull Long saleLotId,
        @NotNull @DecimalMin("0.00") BigDecimal sellingPrice) {
}
