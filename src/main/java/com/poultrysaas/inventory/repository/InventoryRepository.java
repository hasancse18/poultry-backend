package com.poultrysaas.inventory.repository;

import com.poultrysaas.inventory.entity.Inventory;
import com.poultrysaas.inventory.entity.StockPoint;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface InventoryRepository extends JpaRepository<Inventory, Long> {

    Optional<Inventory> findByOrganizationIdAndId(Long organizationId, Long id);

    @Query("""
            select i from Inventory i
            where i.organizationId = :organizationId
              and i.productId = :productId
              and i.stockPoint = com.poultrysaas.inventory.entity.StockPoint.COMPANY
            """)
    Optional<Inventory> findCompanyByOrganizationIdAndProductId(@Param("organizationId") Long organizationId,
                                                                @Param("productId") Long productId);

    @Query("""
            select i from Inventory i
            where i.organizationId = :organizationId
              and i.productId = :productId
              and i.stockPoint = com.poultrysaas.inventory.entity.StockPoint.DEALER
              and i.dealerId = :dealerId
            """)
    Optional<Inventory> findDealerByOrganizationIdAndProductIdAndDealerId(@Param("organizationId") Long organizationId,
                                                                          @Param("productId") Long productId,
                                                                          @Param("dealerId") Long dealerId);

    @Query("""
            select i from Inventory i
            where i.organizationId = :organizationId
              and (:productId is null or i.productId = :productId)
              and (:stockPoint is null or i.stockPoint = :stockPoint)
              and (:dealerId is null or i.dealerId = :dealerId)
            """)
    Page<Inventory> searchByOrganization(@Param("organizationId") Long organizationId,
                                         @Param("productId") Long productId,
                                         @Param("stockPoint") StockPoint stockPoint,
                                         @Param("dealerId") Long dealerId,
                                         Pageable pageable);
}
