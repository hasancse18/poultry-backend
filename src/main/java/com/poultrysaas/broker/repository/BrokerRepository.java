package com.poultrysaas.broker.repository;

import com.poultrysaas.broker.entity.Broker;
import com.poultrysaas.common.entity.Status;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BrokerRepository extends JpaRepository<Broker, Long> {

    Optional<Broker> findByOrganizationIdAndId(Long organizationId, Long id);

    boolean existsByOrganizationIdAndId(Long organizationId, Long id);

    @Query("""
            select b from Broker b
            where b.organizationId = :organizationId
              and (:search = '' or lower(b.name) like lower(concat('%', :search, '%'))
                or lower(coalesce(b.phone, '')) like lower(concat('%', :search, '%')))
              and (:status is null or b.status = :status)
            """)
    Page<Broker> searchByOrganization(@Param("organizationId") Long organizationId,
                                      @Param("search") String search,
                                      @Param("status") Status status,
                                      Pageable pageable);
}
