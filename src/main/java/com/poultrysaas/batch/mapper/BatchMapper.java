package com.poultrysaas.batch.mapper;

import com.poultrysaas.batch.dto.BatchResponse;
import com.poultrysaas.batch.dto.BatchSummary;
import com.poultrysaas.batch.dto.DailyRecordResponse;
import com.poultrysaas.batch.entity.DailyBatchRecord;
import com.poultrysaas.batch.entity.FarmerBatch;
import org.springframework.stereotype.Component;

@Component
public class BatchMapper {

    public BatchResponse toResponse(FarmerBatch batch, BatchSummary summary) {
        return new BatchResponse(
                batch.getId(),
                batch.getOrganizationId(),
                batch.getDealerId(),
                batch.getFarmerId(),
                summary.farmerName(),
                summary.dealerName(),
                batch.getBatchNumber(),
                batch.getPlacementDate(),
                summary.batchAgeDays(),
                batch.getInitialQuantity(),
                batch.getCurrentQuantity(),
                summary.totalMortality(),
                summary.mortalityRate(),
                summary.totalFeedConsumed(),
                summary.totalMedicineUsage(),
                summary.totalVaccineUsage(),
                summary.latestAverageWeight(),
                summary.latestRecordDate(),
                batch.getStatus(),
                batch.getNotes(),
                batch.getCreatedAt(),
                batch.getUpdatedAt());
    }

    public DailyRecordResponse toDailyResponse(DailyBatchRecord record) {
        return new DailyRecordResponse(
                record.getId(),
                record.getOrganizationId(),
                record.getBatchId(),
                record.getRecordDate(),
                record.getMortality(),
                record.getFeedRequired(),
                record.getFeedConsumed(),
                record.getMedicineUsage(),
                record.getVaccineUsage(),
                record.getAverageWeight(),
                record.getNotes(),
                record.getCreatedAt(),
                record.getUpdatedAt());
    }
}
