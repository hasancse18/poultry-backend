package com.poultrysaas.salelot.mapper;

import com.poultrysaas.salelot.dto.SaleLotResponse;
import com.poultrysaas.salelot.entity.SaleLot;
import java.math.BigDecimal;
import org.springframework.stereotype.Component;

@Component
public class SaleLotMapper {

    public SaleLotResponse toResponse(SaleLot lot, String batchNumber, String farmerName, String dealerName,
                                      Long brokerSaleId, Long brokerId, String brokerName,
                                      BigDecimal sellingPrice, BigDecimal sellingAmount) {
        return new SaleLotResponse(
                lot.getId(),
                lot.getOrganizationId(),
                lot.getBatchId(),
                batchNumber,
                lot.getFarmerId(),
                farmerName,
                lot.getDealerId(),
                dealerName,
                lot.getSerialNumber(),
                lot.getPieces(),
                lot.getWeight(),
                lot.getUnitPrice(),
                lot.getTotalAmount(),
                lot.getSaleDate(),
                lot.getBuyerType(),
                lot.getBuyerName(),
                lot.getBuyerPhone(),
                lot.getStatus(),
                brokerSaleId,
                brokerId,
                brokerName,
                sellingPrice,
                sellingAmount,
                lot.getNotes(),
                lot.getCreatedAt(),
                lot.getReversalOfId(),
                lot.getReversalReason(),
                lot.getReversedAt(),
                lot.getReversedBy());
    }
}
