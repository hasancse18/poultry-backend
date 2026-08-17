package com.poultrysaas.batch.repository;

import com.poultrysaas.batch.entity.DailyBatchRecord;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface DailyBatchRecordRepository extends JpaRepository<DailyBatchRecord, Long> {

    Optional<DailyBatchRecord> findByOrganizationIdAndId(Long organizationId, Long id);

    Optional<DailyBatchRecord> findByOrganizationIdAndBatchIdAndRecordDate(Long organizationId, Long batchId,
                                                                           LocalDate recordDate);

    boolean existsByOrganizationIdAndBatchIdAndRecordDate(Long organizationId, Long batchId, LocalDate recordDate);

    Page<DailyBatchRecord> findByOrganizationIdAndBatchId(Long organizationId, Long batchId, Pageable pageable);

    List<DailyBatchRecord> findByOrganizationIdAndBatchId(Long organizationId, Long batchId);

    @Query("""
            select coalesce(sum(d.feedConsumed), 0), coalesce(sum(d.medicineUsage), 0),
                   coalesce(sum(d.vaccineUsage), 0)
            from DailyBatchRecord d
            where d.organizationId = :organizationId and d.batchId = :batchId
            """)
    List<Object[]> usageTotals(@Param("organizationId") Long organizationId,
                               @Param("batchId") Long batchId);
}
