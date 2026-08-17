package com.poultrysaas.broker.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public record BrokerSaleResponse(
        Long id,
        Long organizationId,
        Long brokerId,
        String brokerName,
        Long dealerId,
        Long saleLotId,
        String serialNumber,
        Long batchId,
        String batchNumber,
        Long farmerId,
        String farmerName,
        BigDecimal pieces,
        BigDecimal weight,
        BigDecimal farmerUnitPrice,
        BigDecimal farmerTotalAmount,
        BigDecimal sellingPrice,
        BigDecimal amount,
        LocalDate saleDate,
        Instant createdAt,
        Long reversalOfId,
        String reversalReason,
        Instant reversedAt,
        String reversedBy) {
}
