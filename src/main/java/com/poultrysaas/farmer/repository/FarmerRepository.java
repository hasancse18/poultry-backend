package com.poultrysaas.farmer.repository;

import com.poultrysaas.common.entity.Status;
import com.poultrysaas.farmer.entity.Farmer;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface FarmerRepository extends JpaRepository<Farmer, Long> {

    Optional<Farmer> findByOrganizationIdAndId(Long organizationId, Long id);

    boolean existsByOrganizationIdAndId(Long organizationId, Long id);

    boolean existsByOrganizationIdAndNid(Long organizationId, String nid);

    boolean existsByOrganizationIdAndNidAndIdNot(Long organizationId, String nid, Long id);

    @Query("""
            select f from Farmer f
            where f.organizationId = :organizationId
              and (:dealerId is null or f.dealerId = :dealerId)
              and (:search = '' or lower(f.name) like lower(concat('%', :search, '%'))
                or lower(coalesce(f.village, '')) like lower(concat('%', :search, '%'))
                or lower(coalesce(f.phone, '')) like lower(concat('%', :search, '%')))
              and (:status is null or f.status = :status)
            """)
    Page<Farmer> searchByOrganization(@Param("organizationId") Long organizationId,
                                      @Param("dealerId") Long dealerId,
                                      @Param("search") String search,
                                      @Param("status") Status status,
                                      Pageable pageable);
}
