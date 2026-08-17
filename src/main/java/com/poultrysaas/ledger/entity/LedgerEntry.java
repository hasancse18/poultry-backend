package com.poultrysaas.ledger.entity;

import com.poultrysaas.common.audit.BaseEntity;
import com.poultrysaas.common.entity.TenantScoped;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "ledger_entries")
@Getter
@Setter
public class LedgerEntry extends BaseEntity implements TenantScoped {

    @Column(name = "organization_id", nullable = false)
    private Long organizationId;

    @Column(name = "farmer_id", nullable = false)
    private Long farmerId;

    @Enumerated(EnumType.STRING)
    @Column(name = "entry_type", nullable = false, length = 20)
    private LedgerEntryType entryType;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal amount;

    @Column(name = "transaction_date", nullable = false)
    private LocalDate transactionDate;

    @Column(length = 500)
    private String description;

    @Column(name = "voucher_id")
    private Long voucherId;

    @Column(name = "payment_id")
    private Long paymentId;

    @Column(name = "sale_lot_id")
    private Long saleLotId;

    @Column(name = "return_request_id")
    private Long returnRequestId;
}
