package com.poultrysaas.batch.entity;

import com.poultrysaas.common.audit.BaseEntity;
import com.poultrysaas.common.entity.TenantScoped;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "daily_batch_records")
@Getter
@Setter
public class DailyBatchRecord extends BaseEntity implements TenantScoped {

    @Column(name = "organization_id", nullable = false)
    private Long organizationId;

    @Column(name = "batch_id", nullable = false)
    private Long batchId;

    @Column(name = "record_date", nullable = false)
    private LocalDate recordDate;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal mortality = BigDecimal.ZERO;

    @Column(name = "feed_required", nullable = false, precision = 14, scale = 2)
    private BigDecimal feedRequired = BigDecimal.ZERO;

    @Column(name = "feed_consumed", nullable = false, precision = 14, scale = 2)
    private BigDecimal feedConsumed = BigDecimal.ZERO;

    @Column(name = "medicine_usage", nullable = false, precision = 14, scale = 2)
    private BigDecimal medicineUsage = BigDecimal.ZERO;

    @Column(name = "vaccine_usage", nullable = false, precision = 14, scale = 2)
    private BigDecimal vaccineUsage = BigDecimal.ZERO;

    @Column(name = "average_weight", precision = 14, scale = 2)
    private BigDecimal averageWeight;

    @Column(columnDefinition = "text")
    private String notes;
}
