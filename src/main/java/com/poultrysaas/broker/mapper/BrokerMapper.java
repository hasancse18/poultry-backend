package com.poultrysaas.broker.mapper;

import com.poultrysaas.broker.dto.BrokerLedgerEntryResponse;
import com.poultrysaas.broker.dto.BrokerPaymentResponse;
import com.poultrysaas.broker.dto.BrokerResponse;
import com.poultrysaas.broker.dto.BrokerSaleResponse;
import com.poultrysaas.broker.entity.Broker;
import com.poultrysaas.broker.entity.BrokerLedgerEntry;
import com.poultrysaas.broker.entity.BrokerPayment;
import com.poultrysaas.broker.entity.BrokerSale;
import com.poultrysaas.salelot.entity.SaleLot;
import java.math.BigDecimal;
import org.springframework.stereotype.Component;

@Component
public class BrokerMapper {

    public BrokerResponse toResponse(Broker broker) {
        return new BrokerResponse(
                broker.getId(),
                broker.getOrganizationId(),
                broker.getName(),
                broker.getPhone(),
                broker.getAddress(),
                broker.getStatus(),
                broker.getNotes(),
                broker.getCreatedAt());
    }

    public BrokerSaleResponse toSaleResponse(BrokerSale sale, SaleLot lot,
                                             String brokerName, String farmerName, String batchNumber) {
        return new BrokerSaleResponse(
                sale.getId(),
                sale.getOrganizationId(),
                sale.getBrokerId(),
                brokerName,
                sale.getDealerId(),
                lot.getId(),
                lot.getSerialNumber(),
                lot.getBatchId(),
                batchNumber,
                lot.getFarmerId(),
                farmerName,
                lot.getPieces(),
                lot.getWeight(),
                lot.getUnitPrice(),
                lot.getTotalAmount(),
                sale.getSellingPrice(),
                sale.getAmount(),
                sale.getSaleDate(),
                sale.getCreatedAt(),
                sale.getReversalOfId(),
                sale.getReversalReason(),
                sale.getReversedAt(),
                sale.getReversedBy());
    }

    public BrokerLedgerEntryResponse toLedgerResponse(BrokerLedgerEntry entry) {
        return new BrokerLedgerEntryResponse(
                entry.getId(),
                entry.getOrganizationId(),
                entry.getBrokerId(),
                entry.getEntryType(),
                entry.getAmount(),
                entry.getTransactionDate(),
                entry.getDescription(),
                entry.getSaleId(),
                entry.getPaymentId(),
                entry.getCreatedAt());
    }

    public BrokerPaymentResponse toPaymentResponse(BrokerPayment payment) {
        return new BrokerPaymentResponse(
                payment.getId(),
                payment.getOrganizationId(),
                payment.getBrokerId(),
                payment.getDealerId(),
                payment.getAmount(),
                payment.getPaymentMethod(),
                payment.getReferenceNumber(),
                payment.getPaymentDate(),
                payment.getNotes(),
                payment.getCreatedAt(),
                payment.getStatus(),
                payment.getReversalOfId(),
                payment.getReversalReason(),
                payment.getReversedAt(),
                payment.getReversedBy());
    }

    public BigDecimal computeSaleAmount(BigDecimal weight, BigDecimal sellingPrice) {
        return weight.multiply(sellingPrice);
    }
}
