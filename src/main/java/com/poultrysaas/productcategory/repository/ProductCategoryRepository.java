package com.poultrysaas.productcategory.repository;

import com.poultrysaas.common.entity.Status;
import com.poultrysaas.productcategory.entity.ProductCategory;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProductCategoryRepository extends JpaRepository<ProductCategory, Long> {

    Optional<ProductCategory> findByOrganizationIdAndId(Long organizationId, Long id);

    boolean existsByOrganizationIdAndId(Long organizationId, Long id);

    boolean existsByOrganizationIdAndCode(Long organizationId, String code);

    boolean existsByOrganizationIdAndCodeAndIdNot(Long organizationId, String code, Long id);

    @Query("""
            select c from ProductCategory c
            where c.organizationId = :organizationId
              and (:search = '' or lower(c.name) like lower(concat('%', :search, '%'))
                or lower(coalesce(c.code, '')) like lower(concat('%', :search, '%')))
              and (:status is null or c.status = :status)
            """)
    Page<ProductCategory> searchByOrganization(@Param("organizationId") Long organizationId,
                                               @Param("search") String search,
                                               @Param("status") Status status,
                                               Pageable pageable);
}
