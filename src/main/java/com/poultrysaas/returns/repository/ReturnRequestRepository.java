package com.poultrysaas.returns.repository;

import com.poultrysaas.returns.entity.ReturnRequest;
import com.poultrysaas.returns.entity.ReturnStatus;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ReturnRequestRepository extends JpaRepository<ReturnRequest, Long> {

    Optional<ReturnRequest> findByOrganizationIdAndId(Long organizationId, Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from ReturnRequest r where r.organizationId = :organizationId and r.id = :id")
    Optional<ReturnRequest> findByOrganizationIdAndIdForUpdate(@Param("organizationId") Long organizationId,
                                                               @Param("id") Long id);

    @Query("""
            select r from ReturnRequest r
            where r.organizationId = :organizationId
              and (:farmerId is null or r.farmerId = :farmerId)
              and (:dealerId is null or r.dealerId = :dealerId)
              and (:status is null or r.status = :status)
            """)
    Page<ReturnRequest> searchByOrganization(@Param("organizationId") Long organizationId,
                                             @Param("farmerId") Long farmerId,
                                             @Param("dealerId") Long dealerId,
                                             @Param("status") ReturnStatus status,
                                             Pageable pageable);
}
