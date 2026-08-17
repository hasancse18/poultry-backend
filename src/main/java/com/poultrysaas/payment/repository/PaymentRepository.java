package com.poultrysaas.payment.repository;

import com.poultrysaas.payment.entity.Payment;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

    Optional<Payment> findByOrganizationIdAndId(Long organizationId, Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Payment p where p.organizationId = :organizationId and p.id = :id")
    Optional<Payment> findByOrganizationIdAndIdForUpdate(@Param("organizationId") Long organizationId,
                                                         @Param("id") Long id);

    Optional<Payment> findByOrganizationIdAndIdempotencyKey(Long organizationId, String idempotencyKey);

    Page<Payment> findByOrganizationIdAndFarmerId(Long organizationId, Long farmerId, Pageable pageable);

    Page<Payment> findByOrganizationIdAndFarmerIdAndDealerId(Long organizationId, Long farmerId,
                                                             Long dealerId, Pageable pageable);
}
