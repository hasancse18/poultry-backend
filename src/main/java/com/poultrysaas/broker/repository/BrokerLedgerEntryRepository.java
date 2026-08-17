package com.poultrysaas.broker.repository;

import com.poultrysaas.broker.entity.BrokerLedgerEntry;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BrokerLedgerEntryRepository extends JpaRepository<BrokerLedgerEntry, Long> {

    Optional<BrokerLedgerEntry> findByOrganizationIdAndId(Long organizationId, Long id);

    boolean existsByOrganizationIdAndSaleId(Long organizationId, Long saleId);

    boolean existsByOrganizationIdAndPaymentId(Long organizationId, Long paymentId);

    Page<BrokerLedgerEntry> findByOrganizationIdAndBrokerId(Long organizationId, Long brokerId,
                                                            Pageable pageable);

    List<BrokerLedgerEntry> findByOrganizationIdAndBrokerIdOrderByTransactionDateAscIdAsc(Long organizationId,
                                                                                          Long brokerId);

    @Query("""
            select coalesce(sum(case when e.entryType = com.poultrysaas.broker.entity.BrokerLedgerEntryType.DEBIT
                                     then e.amount else 0 end), 0)
                 - coalesce(sum(case when e.entryType = com.poultrysaas.broker.entity.BrokerLedgerEntryType.CREDIT
                                     then e.amount else 0 end), 0)
            from BrokerLedgerEntry e
            where e.organizationId = :organizationId and e.brokerId = :brokerId
            """)
    BigDecimal outstanding(@Param("organizationId") Long organizationId,
                           @Param("brokerId") Long brokerId);
}
