package com.poultrysaas.broker.repository;

import com.poultrysaas.broker.entity.BrokerPayment;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BrokerPaymentRepository extends JpaRepository<BrokerPayment, Long> {

    Optional<BrokerPayment> findByOrganizationIdAndId(Long organizationId, Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from BrokerPayment p where p.organizationId = :organizationId and p.id = :id")
    Optional<BrokerPayment> findByOrganizationIdAndIdForUpdate(@Param("organizationId") Long organizationId,
                                                               @Param("id") Long id);

    Page<BrokerPayment> findByOrganizationIdAndBrokerId(Long organizationId, Long brokerId, Pageable pageable);

    boolean existsByOrganizationIdAndBrokerId(Long organizationId, Long brokerId);
}
