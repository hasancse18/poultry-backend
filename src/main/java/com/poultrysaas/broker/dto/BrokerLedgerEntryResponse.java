package com.poultrysaas.broker.dto;

import com.poultrysaas.broker.entity.BrokerLedgerEntryType;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public record BrokerLedgerEntryResponse(
        Long id,
        Long organizationId,
        Long brokerId,
        BrokerLedgerEntryType entryType,
        BigDecimal amount,
        LocalDate transactionDate,
        String description,
        Long saleId,
        Long paymentId,
        Instant createdAt) {
}
