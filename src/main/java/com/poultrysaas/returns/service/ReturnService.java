package com.poultrysaas.returns.service;

import com.poultrysaas.common.exception.BusinessException;
import com.poultrysaas.common.exception.ResourceNotFoundException;
import com.poultrysaas.common.response.PageResponse;
import com.poultrysaas.common.security.SecurityUtils;
import com.poultrysaas.common.security.TenantAccessService;
import com.poultrysaas.common.security.UserPrincipal;
import com.poultrysaas.common.service.SequenceService;
import com.poultrysaas.common.util.PageRequestBuilder;
import com.poultrysaas.dealer.entity.Dealer;
import com.poultrysaas.dealer.repository.DealerRepository;
import com.poultrysaas.farmer.entity.Farmer;
import com.poultrysaas.farmer.repository.FarmerRepository;
import com.poultrysaas.inventory.service.InventoryService;
import com.poultrysaas.ledger.service.LedgerService;
import com.poultrysaas.organization.entity.OrganizationType;
import com.poultrysaas.organization.repository.OrganizationRepository;
import com.poultrysaas.product.entity.Product;
import com.poultrysaas.product.repository.ProductRepository;
import com.poultrysaas.returns.dto.ReturnCreateRequest;
import com.poultrysaas.returns.dto.ReturnItemRequest;
import com.poultrysaas.returns.dto.ReturnResponse;
import com.poultrysaas.returns.entity.ReturnRequest;
import com.poultrysaas.returns.entity.ReturnRequestItem;
import com.poultrysaas.returns.entity.ReturnStatus;
import com.poultrysaas.returns.mapper.ReturnMapper;
import com.poultrysaas.returns.repository.ReturnRequestItemRepository;
import com.poultrysaas.returns.repository.ReturnRequestRepository;
import com.poultrysaas.reversal.entity.ReversalDocumentType;
import com.poultrysaas.reversal.entity.TransactionReversal;
import com.poultrysaas.reversal.repository.TransactionReversalRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReturnService {

    private static final String RETURN_PREFIX = "RN";

    private final ReturnRequestRepository returnRepository;
    private final ReturnRequestItemRepository itemRepository;
    private final FarmerRepository farmerRepository;
    private final DealerRepository dealerRepository;
    private final ProductRepository productRepository;
    private final OrganizationRepository organizationRepository;
    private final InventoryService inventoryService;
    private final LedgerService ledgerService;
    private final SequenceService sequenceService;
    private final TransactionReversalRepository reversalRepository;
    private final ReturnMapper mapper;
    private final TenantAccessService tenantAccessService;

    public ReturnService(ReturnRequestRepository returnRepository,
                         ReturnRequestItemRepository itemRepository,
                         FarmerRepository farmerRepository,
                         DealerRepository dealerRepository,
                         ProductRepository productRepository,
                         OrganizationRepository organizationRepository,
                         InventoryService inventoryService,
                         LedgerService ledgerService,
                         SequenceService sequenceService,
                         TransactionReversalRepository reversalRepository,
                         ReturnMapper mapper,
                         TenantAccessService tenantAccessService) {
        this.returnRepository = returnRepository;
        this.itemRepository = itemRepository;
        this.farmerRepository = farmerRepository;
        this.dealerRepository = dealerRepository;
        this.productRepository = productRepository;
        this.organizationRepository = organizationRepository;
        this.inventoryService = inventoryService;
        this.ledgerService = ledgerService;
        this.sequenceService = sequenceService;
        this.reversalRepository = reversalRepository;
        this.mapper = mapper;
        this.tenantAccessService = tenantAccessService;
    }

    @Transactional
    public ReturnResponse create(ReturnCreateRequest request) {
        Long organizationId = tenantAccessService.requiredOrganizationId();
        Farmer farmer = resolveFarmer(organizationId, request.farmerId());

        List<ReturnRequestItem> items = buildItems(organizationId, request.items());

        ReturnRequest returnRequest = new ReturnRequest();
        returnRequest.setOrganizationId(organizationId);
        returnRequest.setFarmerId(farmer.getId());
        returnRequest.setDealerId(farmer.getDealerId());
        returnRequest.setReturnNumber(sequenceService.nextNumber(
                organizationId, SequenceService.DOCUMENT_RETURN, RETURN_PREFIX));
        returnRequest.setStatus(ReturnStatus.PENDING);
        returnRequest.setReturnDate(request.returnDate());
        returnRequest.setNotes(request.notes());
        ReturnRequest saved = returnRepository.save(returnRequest);
        for (ReturnRequestItem item : items) {
            item.setReturnRequestId(saved.getId());
            itemRepository.save(item);
        }
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public PageResponse<ReturnResponse> list(Long farmerId, Long dealerId, ReturnStatus status,
                                             int page, int size, String sort) {
        Long organizationId = tenantAccessService.requiredOrganizationId();
        UserPrincipal user = SecurityUtils.currentUser();
        if (user.getFarmerId() != null) {
            farmerId = user.getFarmerId();
        }
        if (isDealerScoped(user, organizationId)) {
            dealerId = user.getDealerId();
        }
        Pageable pageable = PageRequestBuilder.build(page, size, sort, "returnDate,desc,id,desc");
        Page<ReturnRequest> result = returnRepository.searchByOrganization(
                organizationId, farmerId, dealerId, status, pageable);
        return PageResponse.of(result.map(this::toResponse));
    }

    @Transactional(readOnly = true)
    public ReturnResponse get(Long id) {
        Long organizationId = tenantAccessService.requiredOrganizationId();
        ReturnRequest returnRequest = findScopedReturn(organizationId, id);
        return toResponse(returnRequest);
    }

    @Transactional
    public ReturnResponse approve(Long id) {
        Long organizationId = tenantAccessService.requiredOrganizationId();
        ReturnRequest returnRequest = loadForUpdate(organizationId, id);
        requireStatus(returnRequest, ReturnStatus.PENDING, "Only a pending return can be approved");
        returnRequest.setStatus(ReturnStatus.APPROVED);
        return toResponse(returnRequest);
    }

    @Transactional
    public ReturnResponse reject(Long id) {
        Long organizationId = tenantAccessService.requiredOrganizationId();
        ReturnRequest returnRequest = loadForUpdate(organizationId, id);
        requireStatus(returnRequest, ReturnStatus.PENDING, "Only a pending return can be rejected");
        returnRequest.setStatus(ReturnStatus.REJECTED);
        return toResponse(returnRequest);
    }

    @Transactional
    public ReturnResponse cancel(Long id) {
        Long organizationId = tenantAccessService.requiredOrganizationId();
        ReturnRequest returnRequest = loadForUpdate(organizationId, id);
        requireStatus(returnRequest, ReturnStatus.PENDING, "Only a pending return can be cancelled");
        returnRequest.setStatus(ReturnStatus.CANCELLED);
        return toResponse(returnRequest);
    }

    /**
     * Completes an approved return atomically: increases the dealer's inventory
     * for each returned product, records a RETURN inventory transaction and
     * credits the farmer's ledger. A failure rolls back inventory and ledger.
     */
    @Transactional
    public ReturnResponse complete(Long id) {
        Long organizationId = tenantAccessService.requiredOrganizationId();
        ReturnRequest returnRequest = loadForUpdate(organizationId, id);
        requireStatus(returnRequest, ReturnStatus.APPROVED, "Only an approved return can be completed");

        List<ReturnRequestItem> items = items(organizationId, id)
                .stream()
                .sorted(Comparator.comparing(ReturnRequestItem::getProductId))
                .toList();
        for (ReturnRequestItem item : items) {
            inventoryService.creditReturnedStock(
                    organizationId,
                    returnRequest.getDealerId(),
                    item.getProductId(),
                    item.getQuantity(),
                    returnRequest.getId(),
                    "Return " + returnRequest.getReturnNumber());
        }
        BigDecimal total = items.stream()
                .map(ReturnRequestItem::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        ledgerService.recordReturnCredit(
                organizationId,
                returnRequest.getFarmerId(),
                total,
                returnRequest.getReturnDate(),
                "Return " + returnRequest.getReturnNumber(),
                returnRequest.getId());
        returnRequest.setStatus(ReturnStatus.COMPLETED);
        return toResponse(returnRequest);
    }

    /**
     * Reverses a COMPLETED return in one transaction: the original stays in
     * history (marked REVERSED with reason / acting user / timestamp), a new
     * compensating reversal return is created and linked via reversal_of_id,
     * the dealer's stock for each returned product is decreased (REVERSAL
     * inventory transactions) and the farmer's ledger is debited so outstanding
     * returns to its prior value. A return can be reversed at most once; a
     * return whose stock has already been consumed cannot be reversed.
     */
    @Transactional
    public ReturnResponse reverse(Long id, String reason) {
        Long organizationId = tenantAccessService.requiredOrganizationId();
        ReturnRequest original = loadForUpdate(organizationId, id);
        requireStatus(original, ReturnStatus.COMPLETED, "Only a completed return can be reversed");
        if (original.getReversalOfId() != null) {
            throw new BusinessException("A reversal return cannot be reversed");
        }
        if (reversalRepository.existsByDocumentTypeAndOriginalDocumentId(
                ReversalDocumentType.RETURN, original.getId())) {
            throw new BusinessException("Return is already reversed");
        }

        List<ReturnRequestItem> originalItems = items(organizationId, id)
                .stream()
                .sorted(Comparator.comparing(ReturnRequestItem::getProductId))
                .toList();

        ReturnRequest reversal = new ReturnRequest();
        reversal.setOrganizationId(organizationId);
        reversal.setFarmerId(original.getFarmerId());
        reversal.setDealerId(original.getDealerId());
        reversal.setReturnNumber(sequenceService.nextNumber(
                organizationId, SequenceService.DOCUMENT_RETURN, RETURN_PREFIX));
        reversal.setStatus(ReturnStatus.REVERSED);
        reversal.setReturnDate(LocalDate.now());
        reversal.setReversalOfId(original.getId());
        reversal.setReversalReason(reason);
        reversal.setReversedAt(Instant.now());
        reversal.setReversedBy(SecurityUtils.currentUsername());
        reversal.setNotes("Reversal of return " + original.getReturnNumber());
        ReturnRequest savedReversal = returnRepository.save(reversal);

        List<ReturnRequestItem> reversalItems = copyItems(savedReversal, originalItems);
        for (ReturnRequestItem item : reversalItems) {
            itemRepository.save(item);
        }

        for (ReturnRequestItem item : reversalItems) {
            inventoryService.deductReturnedStock(
                    organizationId,
                    original.getDealerId(),
                    item.getProductId(),
                    item.getQuantity(),
                    savedReversal.getId(),
                    "Reversal of return " + original.getReturnNumber());
        }
        BigDecimal total = reversalItems.stream()
                .map(ReturnRequestItem::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        ledgerService.recordReturnReversalDebit(
                organizationId,
                original.getFarmerId(),
                total,
                LocalDate.now(),
                "Reversal of return " + original.getReturnNumber(),
                savedReversal.getId());

        original.setStatus(ReturnStatus.REVERSED);
        original.setReversedAt(Instant.now());
        original.setReversedBy(SecurityUtils.currentUsername());
        original.setReversalReason(reason);

        TransactionReversal reversalRecord = new TransactionReversal();
        reversalRecord.setOrganizationId(organizationId);
        reversalRecord.setDocumentType(ReversalDocumentType.RETURN);
        reversalRecord.setOriginalDocumentId(original.getId());
        reversalRecord.setReversalDocumentId(savedReversal.getId());
        reversalRecord.setReason(reason);
        reversalRecord.setCreatedBy(SecurityUtils.currentUsername());
        reversalRecord.setCreatedAt(Instant.now());
        reversalRepository.save(reversalRecord);

        return toResponse(savedReversal);
    }

    private List<ReturnRequestItem> copyItems(ReturnRequest reversalReturn,
                                              List<ReturnRequestItem> originals) {
        List<ReturnRequestItem> copies = new ArrayList<>();
        for (ReturnRequestItem original : originals) {
            ReturnRequestItem copy = new ReturnRequestItem();
            copy.setOrganizationId(reversalReturn.getOrganizationId());
            copy.setReturnRequestId(reversalReturn.getId());
            copy.setProductId(original.getProductId());
            copy.setQuantity(original.getQuantity());
            copy.setUnitPrice(original.getUnitPrice());
            copy.setAmount(original.getAmount());
            copy.setReason(original.getReason());
            copies.add(copy);
        }
        return copies;
    }

    private ReturnRequest loadForUpdate(Long organizationId, Long id) {
        ReturnRequest returnRequest = returnRepository.findByOrganizationIdAndIdForUpdate(organizationId, id)
                .orElseThrow(() -> new ResourceNotFoundException("Return request not found"));
        tenantAccessService.assertFarmerAccess(returnRequest.getFarmerId(), returnRequest.getDealerId());
        return returnRequest;
    }

    private ReturnRequest findScopedReturn(Long organizationId, Long id) {
        ReturnRequest returnRequest = returnRepository.findByOrganizationIdAndId(organizationId, id)
                .orElseThrow(() -> new ResourceNotFoundException("Return request not found"));
        tenantAccessService.assertFarmerAccess(returnRequest.getFarmerId(), returnRequest.getDealerId());
        return returnRequest;
    }

    private Farmer resolveFarmer(Long organizationId, Long requestedFarmerId) {
        Long farmerId = SecurityUtils.currentPrincipal()
                .map(UserPrincipal::getFarmerId).orElse(null);
        if (farmerId != null) {
            return findFarmer(organizationId, farmerId);
        }
        if (requestedFarmerId == null) {
            throw new BusinessException("Farmer is required to create a return");
        }
        return findFarmer(organizationId, requestedFarmerId);
    }

    private Farmer findFarmer(Long organizationId, Long farmerId) {
        Farmer farmer = farmerRepository.findByOrganizationIdAndId(organizationId, farmerId)
                .orElseThrow(() -> new ResourceNotFoundException("Farmer not found"));
        tenantAccessService.assertFarmerAccess(farmer.getId(), farmer.getDealerId());
        return farmer;
    }

    private List<ReturnRequestItem> buildItems(Long organizationId, List<ReturnItemRequest> requests) {
        List<ReturnRequestItem> items = new ArrayList<>();
        for (ReturnItemRequest request : requests) {
            Product product = productRepository.findByOrganizationIdAndId(organizationId, request.productId())
                    .orElseThrow(() -> new BusinessException("Product does not exist in this organization"));
            BigDecimal unitPrice = request.unitPrice() == null
                    ? product.getPurchasePrice() : request.unitPrice();
            if (unitPrice.signum() < 0) {
                throw new BusinessException("Unit price must be zero or positive");
            }
            ReturnRequestItem item = new ReturnRequestItem();
            item.setOrganizationId(organizationId);
            item.setProductId(request.productId());
            item.setQuantity(request.quantity());
            item.setUnitPrice(unitPrice);
            item.setAmount(request.quantity().multiply(unitPrice));
            item.setReason(request.reason());
            items.add(item);
        }
        return items;
    }

    private void requireStatus(ReturnRequest returnRequest, ReturnStatus expected, String message) {
        if (returnRequest.getStatus() != expected) {
            throw new BusinessException(message);
        }
    }

    private ReturnResponse toResponse(ReturnRequest returnRequest) {
        List<ReturnRequestItem> items = items(returnRequest.getOrganizationId(), returnRequest.getId());
        String farmerName = farmerRepository.findByOrganizationIdAndId(
                        returnRequest.getOrganizationId(), returnRequest.getFarmerId())
                .map(Farmer::getName).orElse(null);
        String dealerName = dealerRepository.findByOrganizationIdAndId(
                        returnRequest.getOrganizationId(), returnRequest.getDealerId())
                .map(Dealer::getName).orElse(null);
        return mapper.toResponse(returnRequest, items, farmerName, dealerName);
    }

    private List<ReturnRequestItem> items(Long organizationId, Long returnRequestId) {
        return itemRepository.findByOrganizationIdAndReturnRequestId(organizationId, returnRequestId);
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
