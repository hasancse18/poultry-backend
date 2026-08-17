package com.poultrysaas.inventory.repository;

import com.poultrysaas.inventory.entity.InventoryTransaction;
import com.poultrysaas.inventory.entity.InventoryTransactionType;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface InventoryTransactionRepository extends JpaRepository<InventoryTransaction, Long> {

    Optional<InventoryTransaction> findByOrganizationIdAndId(Long organizationId, Long id);

    long countByOrganizationId(Long organizationId);

    @Query("""
            select t from InventoryTransaction t
            where t.organizationId = :organizationId
              and (:productId is null or t.productId = :productId)
              and (:type is null or t.type = :type)
              and (:inventoryId is null or t.inventoryId = :inventoryId)
              and (:dealerId is null or t.dealerId = :dealerId)
            """)
    Page<InventoryTransaction> searchByOrganization(@Param("organizationId") Long organizationId,
                                                    @Param("productId") Long productId,
                                                    @Param("type") InventoryTransactionType type,
                                                    @Param("inventoryId") Long inventoryId,
                                                    @Param("dealerId") Long dealerId,
                                                    Pageable pageable);
}
