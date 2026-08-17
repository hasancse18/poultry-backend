package com.poultrysaas.ledger.dto;

import com.poultrysaas.ledger.entity.LedgerEntryType;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public record LedgerEntryResponse(
        Long id,
        Long organizationId,
        Long farmerId,
        LedgerEntryType entryType,
        BigDecimal amount,
        LocalDate transactionDate,
        String description,
        Long voucherId,
        Long paymentId,
        Long saleLotId,
        Long returnRequestId,
        Instant createdAt) {
}
