package com.poultrysaas.reversal.repository;

import com.poultrysaas.reversal.entity.ReversalDocumentType;
import com.poultrysaas.reversal.entity.TransactionReversal;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TransactionReversalRepository extends JpaRepository<TransactionReversal, Long> {

    Optional<TransactionReversal> findByDocumentTypeAndOriginalDocumentId(ReversalDocumentType documentType,
                                                                          Long originalDocumentId);

    boolean existsByDocumentTypeAndOriginalDocumentId(ReversalDocumentType documentType,
                                                      Long originalDocumentId);
}
