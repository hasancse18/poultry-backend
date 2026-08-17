package com.poultrysaas.reversal.entity;

import com.poultrysaas.common.entity.TenantScoped;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.Getter;
import lombok.Setter;

/**
 * Audit record of a financial document reversal. The database guarantees at
 * most one reversal per original document (unique constraint), which is the
 * backstop preventing double reversal even under concurrency.
 */
@Entity
@Table(name = "transaction_reversals")
@Getter
@Setter
public class TransactionReversal implements TenantScoped {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "organization_id", nullable = false)
    private Long organizationId;

    @Enumerated(EnumType.STRING)
    @Column(name = "document_type", nullable = false, length = 30)
    private ReversalDocumentType documentType;

    @Column(name = "original_document_id", nullable = false)
    private Long originalDocumentId;

    @Column(name = "reversal_document_id", nullable = false)
    private Long reversalDocumentId;

    @Column(nullable = false, length = 500)
    private String reason;

    @Column(name = "created_by", length = 100)
    private String createdBy;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;
}
