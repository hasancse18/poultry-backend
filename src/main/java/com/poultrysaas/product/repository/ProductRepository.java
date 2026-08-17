package com.poultrysaas.product.repository;

import com.poultrysaas.common.entity.Status;
import com.poultrysaas.product.entity.Product;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProductRepository extends JpaRepository<Product, Long> {

    Optional<Product> findByOrganizationIdAndId(Long organizationId, Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Product p where p.organizationId = :organizationId and p.id = :id")
    Optional<Product> findByOrganizationIdAndIdForUpdate(@Param("organizationId") Long organizationId,
                                                         @Param("id") Long id);

    boolean existsByOrganizationIdAndId(Long organizationId, Long id);

    boolean existsByOrganizationIdAndSku(Long organizationId, String sku);

    boolean existsByOrganizationIdAndSkuAndIdNot(Long organizationId, String sku, Long id);

    @Query("""
            select p from Product p
            where p.organizationId = :organizationId
              and (:categoryId is null or p.categoryId = :categoryId)
              and (:search = '' or lower(p.name) like lower(concat('%', :search, '%'))
                or lower(p.sku) like lower(concat('%', :search, '%')))
              and (:status is null or p.status = :status)
            """)
    Page<Product> searchByOrganization(@Param("organizationId") Long organizationId,
                                       @Param("categoryId") Long categoryId,
                                       @Param("search") String search,
                                       @Param("status") Status status,
                                       Pageable pageable);
}
