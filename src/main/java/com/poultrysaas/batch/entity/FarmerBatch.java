package com.poultrysaas.batch.entity;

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
@Table(name = "farmer_batches")
@Getter
@Setter
public class FarmerBatch extends BaseEntity implements TenantScoped {

    @Column(name = "organization_id", nullable = false)
    private Long organizationId;

    @Column(name = "dealer_id", nullable = false)
    private Long dealerId;

    @Column(name = "farmer_id", nullable = false)
    private Long farmerId;

    @Column(name = "batch_number", nullable = false, length = 50)
    private String batchNumber;

    @Column(name = "placement_date", nullable = false)
    private LocalDate placementDate;

    @Column(name = "initial_quantity", nullable = false, precision = 14, scale = 2)
    private BigDecimal initialQuantity;

    @Column(name = "current_quantity", nullable = false, precision = 14, scale = 2)
    private BigDecimal currentQuantity;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private BatchStatus status = BatchStatus.ACTIVE;

    @Column(columnDefinition = "text")
    private String notes;
}
