package com.poultrysaas.batch.repository;

import com.poultrysaas.batch.entity.BatchStatus;
import com.poultrysaas.batch.entity.FarmerBatch;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface FarmerBatchRepository extends JpaRepository<FarmerBatch, Long> {

    Optional<FarmerBatch> findByOrganizationIdAndId(Long organizationId, Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from FarmerBatch b where b.organizationId = :organizationId and b.id = :id")
    Optional<FarmerBatch> findByOrganizationIdAndIdForUpdate(@Param("organizationId") Long organizationId,
                                                             @Param("id") Long id);

    boolean existsByOrganizationIdAndId(Long organizationId, Long id);

    List<FarmerBatch> findByOrganizationIdAndIdIn(Long organizationId, List<Long> ids);

    @Query("""
            select b from FarmerBatch b
            where b.organizationId = :organizationId
              and (:dealerId is null or b.dealerId = :dealerId)
              and (:farmerId is null or b.farmerId = :farmerId)
              and (:status is null or b.status = :status)
            """)
    Page<FarmerBatch> searchByOrganization(@Param("organizationId") Long organizationId,
                                           @Param("dealerId") Long dealerId,
                                           @Param("farmerId") Long farmerId,
                                           @Param("status") BatchStatus status,
                                           Pageable pageable);
}
