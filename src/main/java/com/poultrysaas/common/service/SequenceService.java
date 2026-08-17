package com.poultrysaas.common.service;

import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Concurrency-safe per-organization document numbering backed by the
 * {@code document_sequences} table (V7). The atomic
 * {@code INSERT ... ON CONFLICT ... DO UPDATE ... RETURNING} statement both
 * creates the sequence row on first use and increments it under the row lock,
 * so concurrent callers receive unique, gap-free-ish values. The DB unique
 * constraint on (organization_id, document_number) is the final backstop.
 */
@Service
public class SequenceService {

    public static final String DOCUMENT_VOUCHER = "VOUCHER";
    public static final String DOCUMENT_BATCH = "BATCH";
    public static final String DOCUMENT_RETURN = "RETURN";

    private final EntityManager entityManager;

    public SequenceService(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Transactional
    public long nextValue(Long organizationId, String documentType) {
        Object row = entityManager.createNativeQuery("""
                        INSERT INTO document_sequences (organization_id, document_type, last_value, updated_at)
                        VALUES (:organizationId, :documentType, 1, CURRENT_TIMESTAMP)
                        ON CONFLICT (organization_id, document_type)
                        DO UPDATE SET last_value = document_sequences.last_value + 1,
                                      updated_at = CURRENT_TIMESTAMP
                        RETURNING last_value
                        """)
                .setParameter("organizationId", organizationId)
                .setParameter("documentType", documentType)
                .getSingleResult();
        if (row instanceof Number number) {
            return number.longValue();
        }
        return ((Number) ((Object[]) row)[0]).longValue();
    }

    public String nextNumber(Long organizationId, String documentType, String prefix) {
        return prefix + "-" + nextValue(organizationId, documentType);
    }
}
