package com.poultrysaas.salelot.entity;

import com.poultrysaas.common.audit.BaseEntity;
import com.poultrysaas.common.entity.TenantScoped;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "sale_lots")
@Getter
@Setter
public class SaleLot extends BaseEntity implements TenantScoped {

    @Column(name = "organization_id", nullable = false)
    private Long organizationId;

    @Column(name = "batch_id", nullable = false)
    private Long batchId;

    @Column(name = "farmer_id", nullable = false)
    private Long farmerId;

    @Column(name = "dealer_id", nullable = false)
    private Long dealerId;

    @Column(name = "serial_number", nullable = false, length = 50)
    private String serialNumber;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal pieces;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal weight;

    @Column(name = "unit_price", nullable = false, precision = 14, scale = 2)
    private BigDecimal unitPrice = BigDecimal.ZERO;

    @Column(name = "total_amount", nullable = false, precision = 14, scale = 2)
    private BigDecimal totalAmount;

    @Column(name = "sale_date", nullable = false)
    private LocalDate saleDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "buyer_type", nullable = false, length = 20)
    private BuyerType buyerType;

    @Column(name = "buyer_name", length = 150)
    private String buyerName;

    @Column(name = "buyer_phone", length = 50)
    private String buyerPhone;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private SaleLotStatus status = SaleLotStatus.AVAILABLE;

    @Column(name = "reversal_of_id")
    private Long reversalOfId;

    @Column(name = "reversal_reason", length = 500)
    private String reversalReason;

    @Column(name = "reversed_at")
    private Instant reversedAt;

    @Column(name = "reversed_by", length = 100)
    private String reversedBy;

    @Column(columnDefinition = "text")
    private String notes;
}
