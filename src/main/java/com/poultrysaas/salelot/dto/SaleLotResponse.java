package com.poultrysaas.salelot.dto;

import com.poultrysaas.salelot.entity.BuyerType;
import com.poultrysaas.salelot.entity.SaleLotStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public record SaleLotResponse(
        Long id,
        Long organizationId,
        Long batchId,
        String batchNumber,
        Long farmerId,
        String farmerName,
        Long dealerId,
        String dealerName,
        String serialNumber,
        BigDecimal pieces,
        BigDecimal weight,
        BigDecimal unitPrice,
        BigDecimal totalAmount,
        LocalDate saleDate,
        BuyerType buyerType,
        String buyerName,
        String buyerPhone,
        SaleLotStatus status,
        Long brokerSaleId,
        Long brokerId,
        String brokerName,
        BigDecimal sellingPrice,
        BigDecimal sellingAmount,
        String notes,
        Instant createdAt,
        Long reversalOfId,
        String reversalReason,
        Instant reversedAt,
        String reversedBy) {
}
