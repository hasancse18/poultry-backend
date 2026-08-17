package com.poultrysaas.salelot.repository;

import com.poultrysaas.salelot.entity.BuyerType;
import com.poultrysaas.salelot.entity.SaleLot;
import com.poultrysaas.salelot.entity.SaleLotStatus;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;

public interface SaleLotRepository extends JpaRepository<SaleLot, Long> {

    Optional<SaleLot> findByOrganizationIdAndId(Long organizationId, Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select l from SaleLot l where l.organizationId = :organizationId and l.id = :id")
    Optional<SaleLot> findByOrganizationIdAndIdForUpdate(@Param("organizationId") Long organizationId,
                                                         @Param("id") Long id);

    boolean existsByOrganizationIdAndBatchIdAndSerialNumber(Long organizationId, Long batchId,
                                                            String serialNumber);

    long countByOrganizationIdAndBatchId(Long organizationId, Long batchId);

    @Query("""
            select l from SaleLot l
            where l.organizationId = :organizationId
              and (:batchId is null or l.batchId = :batchId)
              and (:farmerId is null or l.farmerId = :farmerId)
              and (:dealerId is null or l.dealerId = :dealerId)
              and (:buyerType is null or l.buyerType = :buyerType)
              and (:status is null or l.status = :status)
            """)
    Page<SaleLot> searchByOrganization(@Param("organizationId") Long organizationId,
                                       @Param("batchId") Long batchId,
                                       @Param("farmerId") Long farmerId,
                                       @Param("dealerId") Long dealerId,
                                       @Param("buyerType") BuyerType buyerType,
                                       @Param("status") SaleLotStatus status,
                                       Pageable pageable);
}
