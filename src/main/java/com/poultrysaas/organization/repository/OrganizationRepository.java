package com.poultrysaas.organization.repository;

import com.poultrysaas.common.entity.Status;
import com.poultrysaas.organization.entity.Organization;
import com.poultrysaas.organization.entity.OrganizationType;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OrganizationRepository extends JpaRepository<Organization, Long> {

    Optional<Organization> findByCode(String code);

    @Query("select o.type from Organization o where o.id = :id")
    Optional<OrganizationType> findTypeById(@Param("id") Long id);

    boolean existsByCode(String code);

    boolean existsByCodeAndIdNot(String code, Long id);

    @Query("""
            select o from Organization o
            where (:search = '' or lower(o.name) like lower(concat('%', :search, '%'))
                or lower(o.code) like lower(concat('%', :search, '%')))
              and (:status is null or o.status = :status)
            """)
    Page<Organization> search(@Param("search") String search,
                              @Param("status") Status status,
                              Pageable pageable);
}
