package com.poultrysaas.ledger.repository;

import com.poultrysaas.ledger.entity.LedgerEntry;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface LedgerEntryRepository extends JpaRepository<LedgerEntry, Long> {

    Optional<LedgerEntry> findByOrganizationIdAndId(Long organizationId, Long id);

    boolean existsByOrganizationIdAndVoucherId(Long organizationId, Long voucherId);

    boolean existsByOrganizationIdAndPaymentId(Long organizationId, Long paymentId);

    boolean existsByOrganizationIdAndSaleLotId(Long organizationId, Long saleLotId);

    boolean existsByOrganizationIdAndReturnRequestId(Long organizationId, Long returnRequestId);

    Page<LedgerEntry> findByOrganizationIdAndFarmerId(Long organizationId, Long farmerId, Pageable pageable);

    List<LedgerEntry> findByOrganizationIdAndFarmerIdOrderByTransactionDateAscIdAsc(Long organizationId,
                                                                                    Long farmerId);

    @Query("""
            select coalesce(sum(case when e.entryType = com.poultrysaas.ledger.entity.LedgerEntryType.DEBIT
                                     then e.amount else 0 end), 0)
                 - coalesce(sum(case when e.entryType = com.poultrysaas.ledger.entity.LedgerEntryType.CREDIT
                                     then e.amount else 0 end), 0)
            from LedgerEntry e
            where e.organizationId = :organizationId and e.farmerId = :farmerId
            """)
    BigDecimal outstanding(@Param("organizationId") Long organizationId,
                           @Param("farmerId") Long farmerId);
}
