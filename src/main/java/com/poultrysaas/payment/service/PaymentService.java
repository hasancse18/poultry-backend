package com.poultrysaas.payment.service;

import com.poultrysaas.common.exception.BusinessException;
import com.poultrysaas.common.exception.ForbiddenException;
import com.poultrysaas.common.exception.InvalidPaymentException;
import com.poultrysaas.common.exception.ResourceNotFoundException;
import com.poultrysaas.common.response.PageResponse;
import com.poultrysaas.common.security.SecurityUtils;
import com.poultrysaas.common.security.TenantAccessService;
import com.poultrysaas.common.security.UserPrincipal;
import com.poultrysaas.common.util.PageRequestBuilder;
import com.poultrysaas.dealer.repository.DealerRepository;
import com.poultrysaas.farmer.entity.Farmer;
import com.poultrysaas.farmer.repository.FarmerRepository;
import com.poultrysaas.ledger.service.LedgerService;
import com.poultrysaas.payment.dto.PaymentCreateRequest;
import com.poultrysaas.payment.dto.PaymentResponse;
import com.poultrysaas.payment.entity.Payment;
import com.poultrysaas.payment.entity.PaymentMethod;
import com.poultrysaas.payment.entity.PaymentStatus;
import com.poultrysaas.payment.mapper.PaymentMapper;
import com.poultrysaas.payment.repository.PaymentRepository;
import com.poultrysaas.reversal.entity.ReversalDocumentType;
import com.poultrysaas.reversal.entity.TransactionReversal;
import com.poultrysaas.reversal.repository.TransactionReversalRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final FarmerRepository farmerRepository;
    private final DealerRepository dealerRepository;
    private final LedgerService ledgerService;
    private final TransactionReversalRepository reversalRepository;
    private final PaymentMapper mapper;
    private final TenantAccessService tenantAccessService;

    public PaymentService(PaymentRepository paymentRepository,
                          FarmerRepository farmerRepository,
                          DealerRepository dealerRepository,
                          LedgerService ledgerService,
                          TransactionReversalRepository reversalRepository,
                          PaymentMapper mapper,
                          TenantAccessService tenantAccessService) {
        this.paymentRepository = paymentRepository;
        this.farmerRepository = farmerRepository;
        this.dealerRepository = dealerRepository;
        this.ledgerService = ledgerService;
        this.reversalRepository = reversalRepository;
        this.mapper = mapper;
        this.tenantAccessService = tenantAccessService;
    }

    /**
     * Records a farmer payment and the matching farmer ledger CREDIT in one
     * transaction. Outstanding is never stored; it is computed from the ledger.
     * A client-supplied Idempotency-Key returns the existing payment on retry.
     */
    @Transactional
    public PaymentResponse create(Long farmerId, PaymentCreateRequest request, String idempotencyKey) {
        Long organizationId = tenantAccessService.requiredOrganizationId();

        if (idempotencyKey != null && !idempotencyKey.isBlank()) {
            Payment existing = paymentRepository
                    .findByOrganizationIdAndIdempotencyKey(organizationId, idempotencyKey.trim())
                    .orElse(null);
            if (existing != null) {
                return mapper.toResponse(existing);
            }
        }

        Farmer farmer = findScopedFarmer(organizationId, farmerId);
        assertOwnDealerForScopedUser(request.dealerId());
        if (!dealerRepository.existsByOrganizationIdAndId(organizationId, request.dealerId())) {
            throw new BusinessException("Dealer does not exist in this organization");
        }
        validatePaymentRules(request);

        Payment payment = new Payment();
        payment.setOrganizationId(organizationId);
        payment.setFarmerId(farmer.getId());
        payment.setDealerId(request.dealerId());
        payment.setAmount(request.amount());
        payment.setPaymentMethod(request.paymentMethod());
        payment.setReferenceNumber(trimToNull(request.referenceNumber()));
        payment.setPaymentDate(request.paymentDate());
        payment.setNotes(request.notes());
        payment.setStatus(PaymentStatus.POSTED);
        if (idempotencyKey != null && !idempotencyKey.isBlank()) {
            payment.setIdempotencyKey(idempotencyKey.trim());
        }
        Payment saved = paymentRepository.save(payment);

        ledgerService.recordPaymentCredit(
                organizationId,
                farmer.getId(),
                request.amount(),
                request.paymentDate(),
                "Farmer payment " + saved.getId(),
                saved.getId());
        return mapper.toResponse(saved);
    }

    /**
     * Reverses a POSTED payment in one transaction: the original stays in
     * history (marked REVERSED), a compensating reversal payment posts a ledger
     * DEBIT so outstanding returns to its prior value. A payment can be
     * reversed at most once.
     */
    @Transactional
    public PaymentResponse reverse(Long farmerId, Long paymentId, String reason) {
        Long organizationId = tenantAccessService.requiredOrganizationId();
        Farmer farmer = findScopedFarmer(organizationId, farmerId);

        Payment original = paymentRepository.findByOrganizationIdAndIdForUpdate(organizationId, paymentId)
                .orElseThrow(() -> new ResourceNotFoundException("Payment not found"));
        if (!original.getFarmerId().equals(farmer.getId())) {
            throw new ResourceNotFoundException("Payment not found");
        }
        assertOwnDealerForScopedUser(original.getDealerId());
        if (original.getStatus() != PaymentStatus.POSTED) {
            throw new InvalidPaymentException("Only a posted payment can be reversed");
        }
        if (original.getReversalOfId() != null) {
            throw new InvalidPaymentException("A reversal payment cannot be reversed");
        }
        if (reversalRepository.existsByDocumentTypeAndOriginalDocumentId(
                ReversalDocumentType.PAYMENT, original.getId())) {
            throw new InvalidPaymentException("Payment is already reversed");
        }

        Payment reversal = new Payment();
        reversal.setOrganizationId(organizationId);
        reversal.setFarmerId(farmer.getId());
        reversal.setDealerId(original.getDealerId());
        reversal.setAmount(original.getAmount());
        reversal.setPaymentMethod(original.getPaymentMethod());
        reversal.setReferenceNumber(null);
        reversal.setPaymentDate(LocalDate.now());
        reversal.setNotes("Reversal of payment " + original.getId());
        reversal.setStatus(PaymentStatus.REVERSED);
        reversal.setReversalOfId(original.getId());
        reversal.setReversalReason(reason);
        reversal.setReversedAt(Instant.now());
        reversal.setReversedBy(SecurityUtils.currentUsername());
        Payment savedReversal = paymentRepository.save(reversal);

        ledgerService.recordPaymentDebit(
                organizationId,
                farmer.getId(),
                original.getAmount(),
                LocalDate.now(),
                "Reversal of payment " + original.getId(),
                savedReversal.getId());

        original.setStatus(PaymentStatus.REVERSED);
        original.setReversedAt(Instant.now());
        original.setReversedBy(SecurityUtils.currentUsername());
        original.setReversalReason(reason);

        TransactionReversal reversalRecord = new TransactionReversal();
        reversalRecord.setOrganizationId(organizationId);
        reversalRecord.setDocumentType(ReversalDocumentType.PAYMENT);
        reversalRecord.setOriginalDocumentId(original.getId());
        reversalRecord.setReversalDocumentId(savedReversal.getId());
        reversalRecord.setReason(reason);
        reversalRecord.setCreatedBy(SecurityUtils.currentUsername());
        reversalRecord.setCreatedAt(Instant.now());
        reversalRepository.save(reversalRecord);

        return mapper.toResponse(savedReversal);
    }

    @Transactional(readOnly = true)
    public PageResponse<PaymentResponse> list(Long farmerId, int page, int size, String sort) {
        Long organizationId = tenantAccessService.requiredOrganizationId();
        Farmer farmer = findScopedFarmer(organizationId, farmerId);
        Pageable pageable = PageRequestBuilder.build(page, size, sort, "paymentDate,desc");
        Long scopedDealerId = SecurityUtils.currentPrincipal()
                .map(UserPrincipal::getDealerId).orElse(null);
        Page<Payment> result = scopedDealerId != null
                ? paymentRepository.findByOrganizationIdAndFarmerIdAndDealerId(
                        organizationId, farmer.getId(), scopedDealerId, pageable)
                : paymentRepository.findByOrganizationIdAndFarmerId(organizationId, farmer.getId(), pageable);
        return PageResponse.of(result.map(mapper::toResponse));
    }

    private void validatePaymentRules(PaymentCreateRequest request) {
        if (request.amount() == null || request.amount().signum() <= 0) {
            throw new InvalidPaymentException("Payment amount must be greater than zero");
        }
        if (request.paymentMethod() != PaymentMethod.CASH
                && (request.referenceNumber() == null || request.referenceNumber().isBlank())) {
            throw new InvalidPaymentException(
                    "Reference number is required for " + request.paymentMethod());
        }
    }

    private void assertOwnDealerForScopedUser(Long dealerId) {
        Long scopedDealerId = SecurityUtils.currentPrincipal()
                .map(UserPrincipal::getDealerId).orElse(null);
        if (scopedDealerId != null && !scopedDealerId.equals(dealerId)) {
            throw new ForbiddenException("You can only record payments for your own dealer");
        }
    }

    private Farmer findScopedFarmer(Long organizationId, Long farmerId) {
        Farmer farmer = farmerRepository.findByOrganizationIdAndId(organizationId, farmerId)
                .orElseThrow(() -> new ResourceNotFoundException("Farmer not found"));
        tenantAccessService.assertFarmerAccess(farmer.getId(), farmer.getDealerId());
        return farmer;
    }

    private String trimToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
