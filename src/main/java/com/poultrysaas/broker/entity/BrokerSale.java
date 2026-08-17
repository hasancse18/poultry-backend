package com.poultrysaas.broker.entity;

import com.poultrysaas.common.audit.BaseEntity;
import com.poultrysaas.common.entity.TenantScoped;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "broker_sales")
@Getter
@Setter
public class BrokerSale extends BaseEntity implements TenantScoped {

    @Column(name = "organization_id", nullable = false)
    private Long organizationId;

    @Column(name = "dealer_id", nullable = false)
    private Long dealerId;

    @Column(name = "broker_id", nullable = false)
    private Long brokerId;

    @Column(name = "sale_lot_id", nullable = false)
    private Long saleLotId;

    @Column(name = "selling_price", nullable = false, precision = 14, scale = 2)
    private BigDecimal sellingPrice;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal amount;

    @Column(name = "sale_date", nullable = false)
    private LocalDate saleDate;

    @Column(name = "reversal_of_id")
    private Long reversalOfId;

    @Column(name = "reversal_reason", length = 500)
    private String reversalReason;

    @Column(name = "reversed_at")
    private Instant reversedAt;

    @Column(name = "reversed_by", length = 100)
    private String reversedBy;
}
