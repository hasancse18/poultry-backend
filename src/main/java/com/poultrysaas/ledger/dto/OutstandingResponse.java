package com.poultrysaas.ledger.dto;

import java.math.BigDecimal;

public record OutstandingResponse(
        Long farmerId,
        BigDecimal outstandingAmount) {
}
