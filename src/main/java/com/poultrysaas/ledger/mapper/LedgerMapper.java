package com.poultrysaas.ledger.mapper;

import com.poultrysaas.ledger.dto.LedgerEntryResponse;
import com.poultrysaas.ledger.entity.LedgerEntry;
import org.springframework.stereotype.Component;

@Component
public class LedgerMapper {

    public LedgerEntryResponse toResponse(LedgerEntry entry) {
        return new LedgerEntryResponse(
                entry.getId(),
                entry.getOrganizationId(),
                entry.getFarmerId(),
                entry.getEntryType(),
                entry.getAmount(),
                entry.getTransactionDate(),
                entry.getDescription(),
                entry.getVoucherId(),
                entry.getPaymentId(),
                entry.getSaleLotId(),
                entry.getReturnRequestId(),
                entry.getCreatedAt());
    }
}
