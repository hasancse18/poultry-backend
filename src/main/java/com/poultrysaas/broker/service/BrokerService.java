package com.poultrysaas.broker.service;

import com.poultrysaas.broker.dto.BrokerCreateRequest;
import com.poultrysaas.broker.dto.BrokerLedgerEntryResponse;
import com.poultrysaas.broker.dto.BrokerOutstandingResponse;
import com.poultrysaas.broker.dto.BrokerPaymentCreateRequest;
import com.poultrysaas.broker.dto.BrokerPaymentResponse;
import com.poultrysaas.broker.dto.BrokerResponse;
import com.poultrysaas.broker.dto.BrokerSaleItemRequest;
import com.poultrysaas.broker.dto.BrokerSaleRequest;
import com.poultrysaas.broker.dto.BrokerSaleResponse;
import com.poultrysaas.broker.dto.BrokerUpdateRequest;
import com.poultrysaas.broker.entity.Broker;
import com.poultrysaas.broker.entity.BrokerLedgerEntry;
import com.poultrysaas.broker.entity.BrokerLedgerEntryType;
import com.poultrysaas.broker.entity.BrokerPayment;
import com.poultrysaas.broker.entity.BrokerPaymentStatus;
import com.poultrysaas.broker.entity.BrokerSale;
import com.poultrysaas.broker.mapper.BrokerMapper;
import com.poultrysaas.broker.repository.BrokerLedgerEntryRepository;
import com.poultrysaas.broker.repository.BrokerPaymentRepository;
import com.poultrysaas.broker.repository.BrokerRepository;
import com.poultrysaas.broker.repository.BrokerSaleRepository;
import com.poultrysaas.batch.entity.FarmerBatch;
import com.poultrysaas.batch.repository.FarmerBatchRepository;
import com.poultrysaas.common.entity.Status;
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
import com.poultrysaas.organization.entity.OrganizationType;
import com.poultrysaas.organization.repository.OrganizationRepository;
import com.poultrysaas.payment.entity.PaymentMethod;
import com.poultrysaas.reversal.entity.ReversalDocumentType;
import com.poultrysaas.reversal.entity.TransactionReversal;
import com.poultrysaas.reversal.repository.TransactionReversalRepository;
import com.poultrysaas.salelot.entity.SaleLot;
import com.poultrysaas.salelot.entity.SaleLotStatus;
import com.poultrysaas.salelot.repository.SaleLotRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BrokerService {

    private final BrokerRepository brokerRepository;
    private final BrokerSaleRepository saleRepository;
    private final BrokerLedgerEntryRepository ledgerEntryRepository;
    private final BrokerPaymentRepository paymentRepository;
    private final SaleLotRepository saleLotRepository;
    private final FarmerBatchRepository batchRepository;
    private final FarmerRepository farmerRepository;
    private final DealerRepository dealerRepository;
    private final OrganizationRepository organizationRepository;
    private final TransactionReversalRepository reversalRepository;
    private final BrokerMapper mapper;
    private final TenantAccessService tenantAccessService;

    public BrokerService(BrokerRepository brokerRepository,
                         BrokerSaleRepository saleRepository,
                         BrokerLedgerEntryRepository ledgerEntryRepository,
                         BrokerPaymentRepository paymentRepository,
                         SaleLotRepository saleLotRepository,
                         FarmerBatchRepository batchRepository,
                         FarmerRepository farmerRepository,
                         DealerRepository dealerRepository,
                         OrganizationRepository organizationRepository,
                         TransactionReversalRepository reversalRepository,
                         BrokerMapper mapper,
                         TenantAccessService tenantAccessService) {
        this.brokerRepository = brokerRepository;
        this.saleRepository = saleRepository;
        this.ledgerEntryRepository = ledgerEntryRepository;
        this.paymentRepository = paymentRepository;
        this.saleLotRepository = saleLotRepository;
        this.batchRepository = batchRepository;
        this.farmerRepository = farmerRepository;
        this.dealerRepository = dealerRepository;
        this.organizationRepository = organizationRepository;
        this.reversalRepository = reversalRepository;
        this.mapper = mapper;
        this.tenantAccessService = tenantAccessService;
    }

    @Transactional
    public BrokerResponse createBroker(BrokerCreateRequest request) {
        Long organizationId = tenantAccessService.requiredOrganizationId();
        Broker broker = new Broker();
        broker.setOrganizationId(organizationId);
        broker.setName(request.name());
        broker.setPhone(request.phone());
        broker.setAddress(request.address());
        broker.setStatus(Status.ACTIVE);
        broker.setNotes(request.notes());
        return mapper.toResponse(brokerRepository.save(broker));
    }

    @Transactional(readOnly = true)
    public PageResponse<BrokerResponse> listBrokers(String search, Status status,
                                                    int page, int size, String sort) {
        Long organizationId = tenantAccessService.requiredOrganizationId();
        Pageable pageable = PageRequestBuilder.build(page, size, sort, "name,asc");
        String normalizedSearch = search == null ? "" : search.trim();
        Page<Broker> result = brokerRepository.searchByOrganization(
                organizationId, normalizedSearch, status, pageable);
        return PageResponse.of(result.map(mapper::toResponse));
    }

    @Transactional(readOnly = true)
    public BrokerResponse getBroker(Long id) {
        Long organizationId = tenantAccessService.requiredOrganizationId();
        return mapper.toResponse(findScopedBroker(organizationId, id));
    }

    @Transactional
    public BrokerResponse updateBroker(Long id, BrokerUpdateRequest request) {
        Long organizationId = tenantAccessService.requiredOrganizationId();
        Broker broker = findScopedBroker(organizationId, id);
        broker.setName(request.name());
        broker.setPhone(request.phone());
        broker.setAddress(request.address());
        broker.setStatus(request.status());
        broker.setNotes(request.notes());
        return mapper.toResponse(broker);
    }

    @Transactional
    public void deleteBroker(Long id) {
        Long organizationId = tenantAccessService.requiredOrganizationId();
        Broker broker = findScopedBroker(organizationId, id);
        boolean hasSales = saleRepository.findByOrganizationIdAndBrokerId(
                organizationId, id, PageRequestBuilder.build(0, 1, null, "id,desc")).hasContent();
        boolean hasPayments = paymentRepository.existsByOrganizationIdAndBrokerId(organizationId, id);
        if (hasSales || hasPayments) {
            throw new BusinessException("Cannot delete a broker with purchase or payment history");
        }
        brokerRepository.delete(broker);
    }

    /**
     * Dealer sells one or more available lots to a broker in one transaction.
     * Every lot is row-locked, must be AVAILABLE, and creates a broker sale plus
     * the matching broker ledger DEBIT. The unique sale_lot_id constraint is the
     * DB backstop that prevents the same lot being sold twice.
     */
    @Transactional
    public List<BrokerSaleResponse> sellLots(Long brokerId, BrokerSaleRequest request) {
        Long organizationId = tenantAccessService.requiredOrganizationId();
        Broker broker = findScopedBroker(organizationId, brokerId);
        UserPrincipal user = SecurityUtils.currentUser();
        boolean dealerScoped = isDealerScoped(user, organizationId);

        List<Long> lotIds = request.items().stream()
                .map(BrokerSaleItemRequest::saleLotId)
                .distinct()
                .sorted()
                .toList();

        List<BrokerSaleResponse> responses = new ArrayList<>();
        for (Long lotId : lotIds) {
            SaleLot lot = saleLotRepository.findByOrganizationIdAndIdForUpdate(organizationId, lotId)
                    .orElseThrow(() -> new ResourceNotFoundException("Sale lot not found"));
            if (dealerScoped && !user.getDealerId().equals(lot.getDealerId())) {
                throw new ForbiddenException("You can only sell your own dealer's lots");
            }
            if (lot.getStatus() != SaleLotStatus.AVAILABLE) {
                throw new BusinessException("Sale lot " + lot.getSerialNumber()
                        + " is not available for sale");
            }
            BrokerSaleItemRequest item = findItem(request, lotId);
            validateSellingPrice(item.sellingPrice());

            BrokerSale sale = new BrokerSale();
            sale.setOrganizationId(organizationId);
            sale.setDealerId(lot.getDealerId());
            sale.setBrokerId(broker.getId());
            sale.setSaleLotId(lot.getId());
            sale.setSellingPrice(item.sellingPrice());
            sale.setAmount(lot.getWeight().multiply(item.sellingPrice()));
            sale.setSaleDate(request.saleDate());
            BrokerSale saved = saleRepository.save(sale);

            recordSaleDebit(broker, saved, lot);
            lot.setStatus(SaleLotStatus.SOLD);

            responses.add(mapper.toSaleResponse(saved, lot,
                    broker.getName(), farmerName(organizationId, lot.getFarmerId()),
                    batchNumber(organizationId, lot.getBatchId())));
        }
        return responses;
    }

    @Transactional(readOnly = true)
    public PageResponse<BrokerSaleResponse> purchases(Long brokerId, int page, int size, String sort) {
        Long organizationId = tenantAccessService.requiredOrganizationId();
        Broker broker = findScopedBroker(organizationId, brokerId);
        UserPrincipal user = SecurityUtils.currentUser();
        Long dealerId = isDealerScoped(user, organizationId) ? user.getDealerId() : null;
        Pageable pageable = PageRequestBuilder.build(page, size, sort, "saleDate,desc,id,desc");
        Page<BrokerSale> result = saleRepository.searchByOrganization(organizationId, broker.getId(), dealerId, pageable);
        return PageResponse.of(result.map(sale -> {
            SaleLot lot = saleLotRepository.findByOrganizationIdAndId(organizationId, sale.getSaleLotId())
                    .orElseThrow(() -> new ResourceNotFoundException("Sale lot not found"));
            return mapper.toSaleResponse(sale, lot, broker.getName(),
                    farmerName(organizationId, lot.getFarmerId()),
                    batchNumber(organizationId, lot.getBatchId()));
        }));
    }

    @Transactional(readOnly = true)
    public PageResponse<BrokerLedgerEntryResponse> ledger(Long brokerId, int page, int size, String sort) {
        Long organizationId = tenantAccessService.requiredOrganizationId();
        Broker broker = findScopedBroker(organizationId, brokerId);
        Pageable pageable = PageRequestBuilder.build(page, size, sort, "transactionDate,desc,id,desc");
        Page<BrokerLedgerEntry> result = ledgerEntryRepository.findByOrganizationIdAndBrokerId(
                organizationId, broker.getId(), pageable);
        return PageResponse.of(result.map(mapper::toLedgerResponse));
    }

    @Transactional(readOnly = true)
    public List<BrokerLedgerEntryResponse> statement(Long brokerId) {
        Long organizationId = tenantAccessService.requiredOrganizationId();
        Broker broker = findScopedBroker(organizationId, brokerId);
        return ledgerEntryRepository.findByOrganizationIdAndBrokerIdOrderByTransactionDateAscIdAsc(
                        organizationId, broker.getId())
                .stream()
                .map(mapper::toLedgerResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public BrokerOutstandingResponse outstanding(Long brokerId) {
        Long organizationId = tenantAccessService.requiredOrganizationId();
        Broker broker = findScopedBroker(organizationId, brokerId);
        BigDecimal value = ledgerEntryRepository.outstanding(organizationId, broker.getId());
        return new BrokerOutstandingResponse(broker.getId(), value == null ? BigDecimal.ZERO : value);
    }

    /**
     * Broker payment plus the matching broker ledger CREDIT in one transaction.
     */
    @Transactional
    public BrokerPaymentResponse createPayment(Long brokerId, BrokerPaymentCreateRequest request) {
        Long organizationId = tenantAccessService.requiredOrganizationId();
        Broker broker = findScopedBroker(organizationId, brokerId);
        assertOwnDealerForScopedUser(request.dealerId());
        if (!dealerRepository.existsByOrganizationIdAndId(organizationId, request.dealerId())) {
            throw new BusinessException("Dealer does not exist in this organization");
        }
        validatePaymentRules(request);

        BrokerPayment payment = new BrokerPayment();
        payment.setOrganizationId(organizationId);
        payment.setBrokerId(broker.getId());
        payment.setDealerId(request.dealerId());
        payment.setAmount(request.amount());
        payment.setPaymentMethod(request.paymentMethod());
        payment.setReferenceNumber(trimToNull(request.referenceNumber()));
        payment.setPaymentDate(request.paymentDate());
        payment.setNotes(request.notes());
        BrokerPayment saved = paymentRepository.save(payment);

        BrokerLedgerEntry entry = new BrokerLedgerEntry();
        entry.setOrganizationId(organizationId);
        entry.setBrokerId(broker.getId());
        entry.setEntryType(BrokerLedgerEntryType.CREDIT);
        entry.setAmount(saved.getAmount());
        entry.setTransactionDate(saved.getPaymentDate());
        entry.setPaymentId(saved.getId());
        entry.setDescription("Broker payment " + saved.getId());
        ledgerEntryRepository.save(entry);
        return mapper.toPaymentResponse(saved);
    }

    /**
     * Reverses a broker sale in one transaction: the original sale stays in
     * history (marked reversed with reason / acting user / timestamp), a new
     * compensating reversal sale is created and linked via reversal_of_id, the
     * lot returns to AVAILABLE and the broker ledger is credited so
     * outstanding returns to its prior value. A sale can be reversed at most
     * once; the lot may then be sold again.
     */
    @Transactional
    public BrokerSaleResponse reverseSale(Long brokerId, Long saleId, String reason) {
        Long organizationId = tenantAccessService.requiredOrganizationId();
        findScopedBroker(organizationId, brokerId);
        BrokerSale original = saleRepository.findByOrganizationIdAndIdForUpdate(organizationId, saleId)
                .orElseThrow(() -> new ResourceNotFoundException("Broker sale not found"));
        if (!original.getBrokerId().equals(brokerId)) {
            throw new ResourceNotFoundException("Broker sale not found");
        }
        if (original.getReversalOfId() != null) {
            throw new BusinessException("A reversal broker sale cannot be reversed");
        }
        if (reversalRepository.existsByDocumentTypeAndOriginalDocumentId(
                ReversalDocumentType.BROKER_SALE, original.getId())) {
            throw new BusinessException("Broker sale is already reversed");
        }

        SaleLot lot = saleLotRepository.findByOrganizationIdAndIdForUpdate(
                        organizationId, original.getSaleLotId())
                .orElseThrow(() -> new ResourceNotFoundException("Sale lot not found"));

        BrokerSale reversal = new BrokerSale();
        reversal.setOrganizationId(organizationId);
        reversal.setDealerId(original.getDealerId());
        reversal.setBrokerId(original.getBrokerId());
        reversal.setSaleLotId(original.getSaleLotId());
        reversal.setSellingPrice(original.getSellingPrice());
        reversal.setAmount(original.getAmount());
        reversal.setSaleDate(LocalDate.now());
        reversal.setReversalOfId(original.getId());
        reversal.setReversalReason(reason);
        reversal.setReversedAt(Instant.now());
        reversal.setReversedBy(SecurityUtils.currentUsername());
        BrokerSale savedReversal = saleRepository.save(reversal);

        lot.setStatus(SaleLotStatus.AVAILABLE);

        BrokerLedgerEntry entry = new BrokerLedgerEntry();
        entry.setOrganizationId(organizationId);
        entry.setBrokerId(original.getBrokerId());
        entry.setEntryType(BrokerLedgerEntryType.CREDIT);
        entry.setAmount(original.getAmount());
        entry.setTransactionDate(LocalDate.now());
        entry.setSaleId(savedReversal.getId());
        entry.setDescription("Reversal of broker sale serial " + lot.getSerialNumber());
        ledgerEntryRepository.save(entry);

        original.setReversedAt(Instant.now());
        original.setReversedBy(SecurityUtils.currentUsername());
        original.setReversalReason(reason);

        TransactionReversal reversalRecord = new TransactionReversal();
        reversalRecord.setOrganizationId(organizationId);
        reversalRecord.setDocumentType(ReversalDocumentType.BROKER_SALE);
        reversalRecord.setOriginalDocumentId(original.getId());
        reversalRecord.setReversalDocumentId(savedReversal.getId());
        reversalRecord.setReason(reason);
        reversalRecord.setCreatedBy(SecurityUtils.currentUsername());
        reversalRecord.setCreatedAt(Instant.now());
        reversalRepository.save(reversalRecord);

        return mapper.toSaleResponse(savedReversal, lot,
                findScopedBroker(organizationId, original.getBrokerId()).getName(),
                farmerName(organizationId, lot.getFarmerId()),
                batchNumber(organizationId, lot.getBatchId()));
    }

    /**
     * Reverses a broker payment in one transaction: the original stays in
     * history (marked REVERSED with reason / acting user / timestamp), a new
     * compensating reversal payment is created and linked via reversal_of_id
     * and the broker ledger is debited so outstanding returns to its prior
     * value. A payment can be reversed at most once.
     */
    @Transactional
    public BrokerPaymentResponse reversePayment(Long brokerId, Long paymentId, String reason) {
        Long organizationId = tenantAccessService.requiredOrganizationId();
        findScopedBroker(organizationId, brokerId);
        BrokerPayment original = paymentRepository.findByOrganizationIdAndIdForUpdate(organizationId, paymentId)
                .orElseThrow(() -> new ResourceNotFoundException("Broker payment not found"));
        if (!original.getBrokerId().equals(brokerId)) {
            throw new ResourceNotFoundException("Broker payment not found");
        }
        if (original.getStatus() != BrokerPaymentStatus.POSTED) {
            throw new InvalidPaymentException("Only a posted broker payment can be reversed");
        }
        if (original.getReversalOfId() != null) {
            throw new InvalidPaymentException("A reversal broker payment cannot be reversed");
        }
        if (reversalRepository.existsByDocumentTypeAndOriginalDocumentId(
                ReversalDocumentType.BROKER_PAYMENT, original.getId())) {
            throw new InvalidPaymentException("Broker payment is already reversed");
        }

        BrokerPayment reversal = new BrokerPayment();
        reversal.setOrganizationId(organizationId);
        reversal.setBrokerId(original.getBrokerId());
        reversal.setDealerId(original.getDealerId());
        reversal.setAmount(original.getAmount());
        reversal.setPaymentMethod(original.getPaymentMethod());
        reversal.setReferenceNumber(null);
        reversal.setPaymentDate(LocalDate.now());
        reversal.setNotes("Reversal of broker payment " + original.getId());
        reversal.setStatus(BrokerPaymentStatus.REVERSED);
        reversal.setReversalOfId(original.getId());
        reversal.setReversalReason(reason);
        reversal.setReversedAt(Instant.now());
        reversal.setReversedBy(SecurityUtils.currentUsername());
        BrokerPayment savedReversal = paymentRepository.save(reversal);

        BrokerLedgerEntry entry = new BrokerLedgerEntry();
        entry.setOrganizationId(organizationId);
        entry.setBrokerId(original.getBrokerId());
        entry.setEntryType(BrokerLedgerEntryType.DEBIT);
        entry.setAmount(original.getAmount());
        entry.setTransactionDate(LocalDate.now());
        entry.setPaymentId(savedReversal.getId());
        entry.setDescription("Reversal of broker payment " + original.getId());
        ledgerEntryRepository.save(entry);

        original.setStatus(BrokerPaymentStatus.REVERSED);
        original.setReversedAt(Instant.now());
        original.setReversedBy(SecurityUtils.currentUsername());
        original.setReversalReason(reason);

        TransactionReversal reversalRecord = new TransactionReversal();
        reversalRecord.setOrganizationId(organizationId);
        reversalRecord.setDocumentType(ReversalDocumentType.BROKER_PAYMENT);
        reversalRecord.setOriginalDocumentId(original.getId());
        reversalRecord.setReversalDocumentId(savedReversal.getId());
        reversalRecord.setReason(reason);
        reversalRecord.setCreatedBy(SecurityUtils.currentUsername());
        reversalRecord.setCreatedAt(Instant.now());
        reversalRepository.save(reversalRecord);

        return mapper.toPaymentResponse(savedReversal);
    }

    @Transactional(readOnly = true)
    public PageResponse<BrokerPaymentResponse> listPayments(Long brokerId, int page, int size, String sort) {
        Long organizationId = tenantAccessService.requiredOrganizationId();
        Broker broker = findScopedBroker(organizationId, brokerId);
        Pageable pageable = PageRequestBuilder.build(page, size, sort, "paymentDate,desc,id,desc");
        Page<BrokerPayment> result = paymentRepository.findByOrganizationIdAndBrokerId(
                organizationId, broker.getId(), pageable);
        return PageResponse.of(result.map(mapper::toPaymentResponse));
    }

    private BrokerSaleItemRequest findItem(BrokerSaleRequest request, Long lotId) {
        return request.items().stream()
                .filter(i -> i.saleLotId().equals(lotId))
                .findFirst()
                .orElseThrow(() -> new BusinessException("Sale lot item missing for " + lotId));
    }

    private void recordSaleDebit(Broker broker, BrokerSale sale, SaleLot lot) {
        BrokerLedgerEntry entry = new BrokerLedgerEntry();
        entry.setOrganizationId(sale.getOrganizationId());
        entry.setBrokerId(broker.getId());
        entry.setEntryType(BrokerLedgerEntryType.DEBIT);
        entry.setAmount(sale.getAmount());
        entry.setTransactionDate(sale.getSaleDate());
        entry.setSaleId(sale.getId());
        entry.setDescription("Broker sale serial " + lot.getSerialNumber());
        ledgerEntryRepository.save(entry);
    }

    private Broker findScopedBroker(Long organizationId, Long id) {
        return brokerRepository.findByOrganizationIdAndId(organizationId, id)
                .orElseThrow(() -> new ResourceNotFoundException("Broker not found"));
    }

    private void validateSellingPrice(BigDecimal sellingPrice) {
        if (sellingPrice == null || sellingPrice.signum() < 0) {
            throw new BusinessException("Selling price must be zero or positive");
        }
    }

    private void validatePaymentRules(BrokerPaymentCreateRequest request) {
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

    private String farmerName(Long organizationId, Long farmerId) {
        return farmerRepository.findByOrganizationIdAndId(organizationId, farmerId)
                .map(Farmer::getName).orElse(null);
    }

    private String batchNumber(Long organizationId, Long batchId) {
        return batchRepository.findByOrganizationIdAndId(organizationId, batchId)
                .map(FarmerBatch::getBatchNumber).orElse(null);
    }

    private String trimToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }

    private boolean isDealerScoped(UserPrincipal user, Long organizationId) {
        if (user.getDealerId() == null) {
            return false;
        }
        return organizationRepository.findTypeById(organizationId)
                .map(type -> type == OrganizationType.POULTRY_COMPANY)
                .orElse(false);
    }
}
