package com.poultrysaas.voucher.repository;

import com.poultrysaas.voucher.entity.Voucher;
import com.poultrysaas.voucher.entity.VoucherStatus;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface VoucherRepository extends JpaRepository<Voucher, Long> {

    Optional<Voucher> findByOrganizationIdAndId(Long organizationId, Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select v from Voucher v where v.organizationId = :organizationId and v.id = :id")
    Optional<Voucher> findByOrganizationIdAndIdForUpdate(@Param("organizationId") Long organizationId,
                                                         @Param("id") Long id);

    boolean existsByOrganizationIdAndId(Long organizationId, Long id);

    Optional<Voucher> findByOrganizationIdAndIdempotencyKey(Long organizationId, String idempotencyKey);

    @Query("""
            select v from Voucher v
            where v.organizationId = :organizationId
              and (:dealerId is null or v.dealerId = :dealerId)
              and (:farmerId is null or v.farmerId = :farmerId)
              and (:status is null or v.status = :status)
            """)
    Page<Voucher> searchByOrganization(@Param("organizationId") Long organizationId,
                                       @Param("dealerId") Long dealerId,
                                       @Param("farmerId") Long farmerId,
                                       @Param("status") VoucherStatus status,
                                       Pageable pageable);
}
