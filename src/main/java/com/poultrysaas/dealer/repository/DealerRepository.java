package com.poultrysaas.dealer.repository;

import com.poultrysaas.common.entity.Status;
import com.poultrysaas.dealer.entity.Dealer;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface DealerRepository extends JpaRepository<Dealer, Long> {

    Optional<Dealer> findByOrganizationIdAndId(Long organizationId, Long id);

    Optional<Dealer> findFirstByOrganizationId(Long organizationId);

    boolean existsByOrganizationId(Long organizationId);

    boolean existsByOrganizationIdAndId(Long organizationId, Long id);

    boolean existsByOrganizationIdAndNid(Long organizationId, String nid);

    boolean existsByOrganizationIdAndNidAndIdNot(Long organizationId, String nid, Long id);

    @Query("""
            select d from Dealer d
            where d.organizationId = :organizationId
              and (:search = '' or lower(d.name) like lower(concat('%', :search, '%'))
                or lower(coalesce(d.shopName, '')) like lower(concat('%', :search, '%'))
                or lower(coalesce(d.phone, '')) like lower(concat('%', :search, '%')))
              and (:status is null or d.status = :status)
            """)
    Page<Dealer> searchByOrganization(@Param("organizationId") Long organizationId,
                                      @Param("search") String search,
                                      @Param("status") Status status,
                                      Pageable pageable);
}
