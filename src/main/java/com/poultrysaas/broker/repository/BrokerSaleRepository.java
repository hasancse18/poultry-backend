package com.poultrysaas.broker.repository;

import com.poultrysaas.broker.entity.BrokerSale;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BrokerSaleRepository extends JpaRepository<BrokerSale, Long> {

    Optional<BrokerSale> findByOrganizationIdAndId(Long organizationId, Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from BrokerSale s where s.organizationId = :organizationId and s.id = :id")
    Optional<BrokerSale> findByOrganizationIdAndIdForUpdate(@Param("organizationId") Long organizationId,
                                                            @Param("id") Long id);

    /**
     * Returns the active (non-reversed) broker sale for a lot. After a broker
     * sale is reversed the lot becomes AVAILABLE and can be sold again, so more
     * than one broker_sales row can reference the same lot over time.
     */
    Optional<BrokerSale> findFirstByOrganizationIdAndSaleLotIdAndReversalOfIdIsNullAndReversedAtIsNull(
            Long organizationId, Long saleLotId);

    boolean existsByOrganizationIdAndSaleLotId(Long organizationId, Long saleLotId);

    Page<BrokerSale> findByOrganizationIdAndBrokerId(Long organizationId, Long brokerId, Pageable pageable);

    @Query("""
            select s from BrokerSale s
            where s.organizationId = :organizationId
              and (:brokerId is null or s.brokerId = :brokerId)
              and (:dealerId is null or s.dealerId = :dealerId)
            """)
    Page<BrokerSale> searchByOrganization(@Param("organizationId") Long organizationId,
                                          @Param("brokerId") Long brokerId,
                                          @Param("dealerId") Long dealerId,
                                          Pageable pageable);

    List<BrokerSale> findByOrganizationIdAndIdIn(Long organizationId, List<Long> ids);
}
