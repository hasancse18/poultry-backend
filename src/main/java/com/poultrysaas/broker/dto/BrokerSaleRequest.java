package com.poultrysaas.broker.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import java.util.List;

public record BrokerSaleRequest(
        @NotNull LocalDate saleDate,
        @NotEmpty @Valid List<BrokerSaleItemRequest> items) {
}
