package com.poultrysaas.broker.dto;

import java.math.BigDecimal;

public record BrokerOutstandingResponse(
        Long brokerId,
        BigDecimal outstandingAmount) {
}
