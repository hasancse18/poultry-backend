package com.poultrysaas.voucher.service;

import com.poultrysaas.common.exception.BusinessException;
import com.poultrysaas.common.exception.ForbiddenException;
import com.poultrysaas.common.exception.InsufficientStockException;
import com.poultrysaas.common.exception.InvalidVoucherException;
import com.poultrysaas.common.exception.ResourceNotFoundException;
import com.poultrysaas.common.response.PageResponse;
import com.poultrysaas.common.security.SecurityUtils;
import com.poultrysaas.common.security.TenantAccessService;
import com.poultrysaas.common.security.UserPrincipal;
import com.poultrysaas.common.service.SequenceService;
import com.poultrysaas.common.util.PageRequestBuilder;
import com.poultrysaas.dealer.repository.DealerRepository;
import com.poultrysaas.farmer.entity.Farmer;
import com.poultrysaas.farmer.repository.FarmerRepository;
import com.poultrysaas.inventory.entity.Inventory;
import com.poultrysaas.inventory.entity.InventoryTransaction;
import com.poultrysaas.inventory.entity.InventoryTransactionType;
import com.poultrysaas.inventory.entity.StockPoint;
import com.poultrysaas.inventory.repository.InventoryRepository;
import com.poultrysaas.inventory.repository.InventoryTransactionRepository;
import com.poultrysaas.ledger.service.LedgerService;
import com.poultrysaas.organization.entity.OrganizationType;
import com.poultrysaas.organization.repository.OrganizationRepository;
import com.poultrysaas.product.entity.Product;
import com.poultrysaas.product.repository.ProductRepository;
import com.poultrysaas.reversal.entity.ReversalDocumentType;
import com.poultrysaas.reversal.entity.TransactionReversal;
import com.poultrysaas.reversal.repository.TransactionReversalRepository;
import com.poultrysaas.voucher.dto.VoucherCreateRequest;
import com.poultrysaas.voucher.dto.VoucherItemRequest;
import com.poultrysaas.voucher.dto.VoucherResponse;
import com.poultrysaas.voucher.dto.VoucherUpdateRequest;
import com.poultrysaas.voucher.entity.Voucher;
import com.poultrysaas.voucher.entity.VoucherItem;
import com.poultrysaas.voucher.entity.VoucherStatus;
import com.poultrysaas.voucher.mapper.VoucherMapper;
import com.poultrysaas.voucher.repository.VoucherItemRepository;
import com.poultrysaas.voucher.repository.VoucherRepository;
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
public class VoucherService {

    private static final String VOUCHER_PREFIX = "VCHR";

    private final VoucherRepository voucherRepository;
    private final VoucherItemRepository itemRepository;
    private final FarmerRepository farmerRepository;
    private final DealerRepository dealerRepository;
    private final ProductRepository productRepository;
    private final InventoryRepository inventoryRepository;
    private final InventoryTransactionRepository transactionRepository;
    private final OrganizationRepository organizationRepository;
    private final TransactionReversalRepository reversalRepository;
    private final LedgerService ledgerService;
    private final SequenceService sequenceService;
    private final VoucherMapper mapper;
    private final TenantAccessService tenantAccessService;

    public VoucherService(VoucherRepository voucherRepository,
                          VoucherItemRepository itemRepository,
                          FarmerRepository farmerRepository,
                          DealerRepository dealerRepository,
                          ProductRepository productRepository,
                          InventoryRepository inventoryRepository,
                          InventoryTransactionRepository transactionRepository,
                          OrganizationRepository organizationRepository,
                          TransactionReversalRepository reversalRepository,
                          LedgerService ledgerService,
                          SequenceService sequenceService,
                          VoucherMapper mapper,
                          TenantAccessService tenantAccessService) {
        this.voucherRepository = voucherRepository;
        this.itemRepository = itemRepository;
        this.farmerRepository = farmerRepository;
        this.dealerRepository = dealerRepository;
        this.productRepository = productRepository;
        this.inventoryRepository = inventoryRepository;
        this.transactionRepository = transactionRepository;
        this.organizationRepository = organizationRepository;
        this.reversalRepository = reversalRepository;
        this.ledgerService = ledgerService;
        this.sequenceService = sequenceService;
        this.mapper = mapper;
        this.tenantAccessService = tenantAccessService;
    }

    @Transactional
    public VoucherResponse create(VoucherCreateRequest request, String idempotencyKey) {
        Long organizationId = tenantAccessService.requiredOrganizationId();

        if (idempotencyKey != null && !idempotencyKey.isBlank()) {
            Voucher existing = voucherRepository
                    .findByOrganizationIdAndIdempotencyKey(organizationId, idempotencyKey.trim())
                    .orElse(null);
            if (existing != null) {
                return mapper.toResponse(existing, items(organizationId, existing.getId()));
            }
        }

        assertOwnDealerForScopedUser(request.dealerId());
        validateDealerInOrganization(organizationId, request.dealerId());
        validateFarmerBelongsToDealer(organizationId, request.dealerId(), request.farmerId());

        List<VoucherItem> items = buildItems(organizationId, request.items());
        BigDecimal subtotal = total(items);
        BigDecimal discount = normalizeDiscount(request.discount());
        validateDiscount(subtotal, discount);

        Voucher voucher = new Voucher();
        voucher.setOrganizationId(organizationId);
        voucher.setDealerId(request.dealerId());
        voucher.setFarmerId(request.farmerId());
        voucher.setVoucherDate(request.voucherDate());
        voucher.setVoucherNumber(sequenceService.nextNumber(
                organizationId, SequenceService.DOCUMENT_VOUCHER, VOUCHER_PREFIX));
        voucher.setSubtotal(subtotal);
        voucher.setDiscount(discount);
        voucher.setTotalAmount(subtotal.subtract(discount));
        voucher.setStatus(VoucherStatus.DRAFT);
        if (idempotencyKey != null && !idempotencyKey.isBlank()) {
            voucher.setIdempotencyKey(idempotencyKey.trim());
        }
        Voucher saved = voucherRepository.save(voucher);
        persistItems(saved, items);
        return mapper.toResponse(saved, items);
    }

    @Transactional(readOnly = true)
    public PageResponse<VoucherResponse> list(Long dealerId, Long farmerId, VoucherStatus status,
                                              int page, int size, String sort) {
        Long organizationId = tenantAccessService.requiredOrganizationId();
        UserPrincipal user = SecurityUtils.currentUser();
        if (user.getFarmerId() != null) {
            farmerId = user.getFarmerId();
        }
        if (isDealerScoped(user, organizationId)) {
            dealerId = user.getDealerId();
        }
        Pageable pageable = PageRequestBuilder.build(page, size, sort, "id,desc");
        Page<Voucher> result = voucherRepository.searchByOrganization(
                organizationId, dealerId, farmerId, status, pageable);
        return PageResponse.of(result.map(v -> mapper.toResponse(
                v, itemRepository.findByOrganizationIdAndVoucherId(organizationId, v.getId()))));
    }

    @Transactional(readOnly = true)
    public VoucherResponse get(Long id) {
        Long organizationId = tenantAccessService.requiredOrganizationId();
        Voucher voucher = voucherRepository.findByOrganizationIdAndId(organizationId, id)
                .orElseThrow(() -> new ResourceNotFoundException("Voucher not found"));
        assertReadAccess(voucher, organizationId);
        return mapper.toResponse(voucher,
                itemRepository.findByOrganizationIdAndVoucherId(organizationId, id));
    }

    @Transactional
    public VoucherResponse update(Long id, VoucherUpdateRequest request) {
        Long organizationId = tenantAccessService.requiredOrganizationId();
        Voucher voucher = voucherRepository.findByOrganizationIdAndIdForUpdate(organizationId, id)
                .orElseThrow(() -> new ResourceNotFoundException("Voucher not found"));
        assertDealerAccess(voucher, organizationId);
        if (voucher.getStatus() != VoucherStatus.DRAFT) {
            throw new InvalidVoucherException("Only a draft voucher can be updated");
        }
        assertOwnDealerForScopedUser(request.dealerId());
        validateDealerInOrganization(organizationId, request.dealerId());
        validateFarmerBelongsToDealer(organizationId, request.dealerId(), request.farmerId());

        List<VoucherItem> items = buildItems(organizationId, request.items());
        BigDecimal subtotal = total(items);
        BigDecimal discount = normalizeDiscount(request.discount());
        validateDiscount(subtotal, discount);

        voucher.setDealerId(request.dealerId());
        voucher.setFarmerId(request.farmerId());
        voucher.setVoucherDate(request.voucherDate());
        voucher.setSubtotal(subtotal);
        voucher.setDiscount(discount);
        voucher.setTotalAmount(subtotal.subtract(discount));

        itemRepository.deleteByOrganizationIdAndVoucherId(organizationId, id);
        persistItems(voucher, items);
        return mapper.toResponse(voucher, items);
    }

    @Transactional
    public VoucherResponse confirm(Long id) {
        Long organizationId = tenantAccessService.requiredOrganizationId();
        Voucher voucher = voucherRepository.findByOrganizationIdAndIdForUpdate(organizationId, id)
                .orElseThrow(() -> new ResourceNotFoundException("Voucher not found"));
        assertDealerAccess(voucher, organizationId);
        if (voucher.getStatus() != VoucherStatus.DRAFT) {
            throw new InvalidVoucherException("Only a draft voucher can be confirmed");
        }
        voucher.setStatus(VoucherStatus.CONFIRMED);
        return mapper.toResponse(voucher, items(organizationId, id));
    }

    @Transactional
    public VoucherResponse cancel(Long id) {
        Long organizationId = tenantAccessService.requiredOrganizationId();
        Voucher voucher = voucherRepository.findByOrganizationIdAndIdForUpdate(organizationId, id)
                .orElseThrow(() -> new ResourceNotFoundException("Voucher not found"));
        assertDealerAccess(voucher, organizationId);
        if (voucher.getStatus() == VoucherStatus.POSTED) {
            throw new InvalidVoucherException("A posted voucher cannot be cancelled");
        }
        if (voucher.getStatus() == VoucherStatus.REVERSED) {
            throw new InvalidVoucherException("A reversed voucher cannot be cancelled");
        }
        if (voucher.getStatus() == VoucherStatus.CANCELLED) {
            throw new InvalidVoucherException("Voucher is already cancelled");
        }
        voucher.setStatus(VoucherStatus.CANCELLED);
        return mapper.toResponse(voucher, items(organizationId, id));
    }

    /**
     * Posts a CONFIRMED voucher in one transaction: validates tenant/dealer/
     * farmer/stock, locks the voucher row and all product rows, reduces the
     * dealer's inventory, records inventory transactions, finalizes the voucher
     * and creates the farmer ledger DEBIT. Any failure rolls back everything.
     */
    @Transactional
    public VoucherResponse post(Long id) {
        Long organizationId = tenantAccessService.requiredOrganizationId();
        Voucher voucher = voucherRepository.findByOrganizationIdAndIdForUpdate(organizationId, id)
                .orElseThrow(() -> new ResourceNotFoundException("Voucher not found"));
        assertDealerAccess(voucher, organizationId);
        if (voucher.getStatus() != VoucherStatus.CONFIRMED) {
            throw new InvalidVoucherException("Only a confirmed voucher can be posted");
        }
        validateFarmerBelongsToDealer(organizationId, voucher.getDealerId(), voucher.getFarmerId());

        List<VoucherItem> items = itemRepository.findByOrganizationIdAndVoucherId(organizationId, id);
        lockProductsInOrder(organizationId, items);
        for (VoucherItem item : items) {
            deductDealerStock(organizationId, voucher, item);
        }
        voucher.setStatus(VoucherStatus.POSTED);
        ledgerService.recordVoucherDebit(voucher);
        return mapper.toResponse(voucher, items);
    }

    /**
     * Reverses a POSTED voucher in one transaction: keeps the original
     * untouched, creates a compensating reversal voucher (POSTED, linked via
     * reversal_of_id), restores the dealer's stock with REVERSAL inventory
     * transactions and credits the farmer's ledger so outstanding returns to
     * its prior value. The original is marked REVERSED. Any failure rolls back
     * everything. A reversed voucher cannot be reversed again.
     */
    @Transactional
    public VoucherResponse reverse(Long id, String reason) {
        Long organizationId = tenantAccessService.requiredOrganizationId();
        Voucher original = voucherRepository.findByOrganizationIdAndIdForUpdate(organizationId, id)
                .orElseThrow(() -> new ResourceNotFoundException("Voucher not found"));
        assertDealerAccess(original, organizationId);
        if (original.getStatus() != VoucherStatus.POSTED) {
            throw new InvalidVoucherException("Only a posted voucher can be reversed");
        }
        if (original.getReversalOfId() != null) {
            throw new InvalidVoucherException("A reversal voucher cannot be reversed");
        }
        if (reversalRepository.existsByDocumentTypeAndOriginalDocumentId(
                ReversalDocumentType.VOUCHER, original.getId())) {
            throw new InvalidVoucherException("Voucher is already reversed");
        }

        List<VoucherItem> items = itemRepository.findByOrganizationIdAndVoucherId(organizationId, id);
        lockProductsInOrder(organizationId, items);

        Voucher reversal = new Voucher();
        reversal.setOrganizationId(organizationId);
        reversal.setDealerId(original.getDealerId());
        reversal.setFarmerId(original.getFarmerId());
        reversal.setVoucherDate(LocalDate.now());
        reversal.setVoucherNumber(sequenceService.nextNumber(
                organizationId, SequenceService.DOCUMENT_VOUCHER, VOUCHER_PREFIX));
        reversal.setSubtotal(original.getSubtotal());
        reversal.setDiscount(original.getDiscount());
        reversal.setTotalAmount(original.getTotalAmount());
        reversal.setStatus(VoucherStatus.POSTED);
        reversal.setReversalOfId(original.getId());
        reversal.setReversalReason(reason);
        reversal.setReversedAt(Instant.now());
        reversal.setReversedBy(SecurityUtils.currentUsername());
        Voucher savedReversal = voucherRepository.save(reversal);

        List<VoucherItem> reversalItems = copyItems(savedReversal, items);
        persistItems(savedReversal, reversalItems);

        for (VoucherItem item : reversalItems) {
            restoreDealerStock(organizationId, savedReversal, item);
        }
        ledgerService.recordVoucherCredit(savedReversal,
                "Reversal of voucher " + original.getVoucherNumber());

        markReversed(original, reason);

        TransactionReversal reversalRecord = new TransactionReversal();
        reversalRecord.setOrganizationId(organizationId);
        reversalRecord.setDocumentType(ReversalDocumentType.VOUCHER);
        reversalRecord.setOriginalDocumentId(original.getId());
        reversalRecord.setReversalDocumentId(savedReversal.getId());
        reversalRecord.setReason(reason);
        reversalRecord.setCreatedBy(SecurityUtils.currentUsername());
        reversalRecord.setCreatedAt(Instant.now());
        reversalRepository.save(reversalRecord);

        return mapper.toResponse(savedReversal, reversalItems);
    }

    private void restoreDealerStock(Long organizationId, Voucher reversalVoucher, VoucherItem item) {
        Inventory inventory = getOrCreateDealerInventory(
                organizationId, reversalVoucher.getDealerId(), item.getProductId());
        BigDecimal newQuantity = inventory.getQuantity().add(item.getQuantity());
        inventory.setQuantity(newQuantity);
        recordReversalTransaction(inventory, reversalVoucher, item, newQuantity);
    }

    private void recordReversalTransaction(Inventory inventory, Voucher reversalVoucher, VoucherItem item,
                                           BigDecimal balanceAfter) {
        InventoryTransaction transaction = new InventoryTransaction();
        transaction.setOrganizationId(inventory.getOrganizationId());
        transaction.setProductId(inventory.getProductId());
        transaction.setInventoryId(inventory.getId());
        transaction.setDealerId(inventory.getDealerId());
        transaction.setType(InventoryTransactionType.REVERSAL);
        transaction.setQuantity(item.getQuantity());
        transaction.setUnitCost(item.getUnitPrice());
        transaction.setBalanceAfter(balanceAfter);
        transaction.setReferenceType("VOUCHER");
        transaction.setReferenceId(reversalVoucher.getId());
        transaction.setVoucherId(reversalVoucher.getId());
        transaction.setTransactionDate(Instant.now());
        transaction.setRemarks("Reversal of voucher " + reversalVoucher.getVoucherNumber());
        transactionRepository.save(transaction);
    }

    private List<VoucherItem> copyItems(Voucher reversalVoucher, List<VoucherItem> originals) {
        List<VoucherItem> copies = new ArrayList<>();
        for (VoucherItem original : originals) {
            VoucherItem copy = new VoucherItem();
            copy.setOrganizationId(reversalVoucher.getOrganizationId());
            copy.setVoucherId(reversalVoucher.getId());
            copy.setProductId(original.getProductId());
            copy.setQuantity(original.getQuantity());
            copy.setUnitPrice(original.getUnitPrice());
            copy.setAmount(original.getAmount());
            copies.add(copy);
        }
        return copies;
    }

    private void markReversed(Voucher original, String reason) {
        original.setStatus(VoucherStatus.REVERSED);
        original.setReversedAt(Instant.now());
        original.setReversedBy(SecurityUtils.currentUsername());
        original.setReversalReason(reason);
    }

    private void deductDealerStock(Long organizationId, Voucher voucher, VoucherItem item) {
        Inventory inventory = getOrCreateDealerInventory(organizationId, voucher.getDealerId(), item.getProductId());
        BigDecimal newQuantity = inventory.getQuantity().subtract(item.getQuantity());
        if (newQuantity.signum() < 0) {
            throw new InsufficientStockException(
                    "Insufficient dealer stock for product " + item.getProductId());
        }
        inventory.setQuantity(newQuantity);
        recordSaleTransaction(inventory, voucher, item, newQuantity);
    }

    private Inventory getOrCreateDealerInventory(Long organizationId, Long dealerId, Long productId) {
        return inventoryRepository.findDealerByOrganizationIdAndProductIdAndDealerId(
                        organizationId, productId, dealerId)
                .orElseGet(() -> {
                    Inventory inventory = new Inventory();
                    inventory.setOrganizationId(organizationId);
                    inventory.setProductId(productId);
                    inventory.setStockPoint(StockPoint.DEALER);
                    inventory.setDealerId(dealerId);
                    inventory.setQuantity(BigDecimal.ZERO);
                    return inventoryRepository.save(inventory);
                });
    }

    private void recordSaleTransaction(Inventory inventory, Voucher voucher, VoucherItem item,
                                       BigDecimal balanceAfter) {
        InventoryTransaction transaction = new InventoryTransaction();
        transaction.setOrganizationId(inventory.getOrganizationId());
        transaction.setProductId(inventory.getProductId());
        transaction.setInventoryId(inventory.getId());
        transaction.setDealerId(inventory.getDealerId());
        transaction.setType(InventoryTransactionType.SALE);
        transaction.setQuantity(item.getQuantity().negate());
        transaction.setUnitCost(item.getUnitPrice());
        transaction.setBalanceAfter(balanceAfter);
        transaction.setReferenceType("VOUCHER");
        transaction.setReferenceId(voucher.getId());
        transaction.setVoucherId(voucher.getId());
        transaction.setTransactionDate(Instant.now());
        transaction.setRemarks("Voucher " + voucher.getVoucherNumber());
        transactionRepository.save(transaction);
    }

    private void lockProductsInOrder(Long organizationId, List<VoucherItem> items) {
        items.stream()
                .map(VoucherItem::getProductId)
                .distinct()
                .sorted()
                .forEach(productId -> productRepository.findByOrganizationIdAndIdForUpdate(organizationId, productId)
                        .orElseThrow(() -> new BusinessException("Product does not exist in this organization")));
    }

    private List<VoucherItem> buildItems(Long organizationId, List<VoucherItemRequest> requests) {
        List<VoucherItem> items = new ArrayList<>();
        for (VoucherItemRequest request : requests) {
            productRepository.findByOrganizationIdAndId(organizationId, request.productId())
                    .orElseThrow(() -> new BusinessException("Product does not exist in this organization"));
            VoucherItem item = new VoucherItem();
            item.setOrganizationId(organizationId);
            item.setProductId(request.productId());
            item.setQuantity(request.quantity());
            item.setUnitPrice(request.unitPrice());
            item.setAmount(request.quantity().multiply(request.unitPrice()));
            items.add(item);
        }
        return items;
    }

    private void persistItems(Voucher voucher, List<VoucherItem> items) {
        for (VoucherItem item : items) {
            item.setVoucherId(voucher.getId());
            itemRepository.save(item);
        }
    }

    private List<VoucherItem> items(Long organizationId, Long voucherId) {
        return itemRepository.findByOrganizationIdAndVoucherId(organizationId, voucherId);
    }

    private BigDecimal total(List<VoucherItem> items) {
        return items.stream()
                .map(VoucherItem::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private BigDecimal normalizeDiscount(BigDecimal discount) {
        return discount == null ? BigDecimal.ZERO : discount;
    }

    private void validateDiscount(BigDecimal subtotal, BigDecimal discount) {
        if (discount.signum() < 0 || discount.compareTo(subtotal) > 0) {
            throw new BusinessException("Discount must be between 0 and subtotal");
        }
    }

    private void validateFarmerBelongsToDealer(Long organizationId, Long dealerId, Long farmerId) {
        Farmer farmer = farmerRepository.findByOrganizationIdAndId(organizationId, farmerId)
                .orElseThrow(() -> new BusinessException("Farmer does not exist in this organization"));
        if (!farmer.getDealerId().equals(dealerId)) {
            throw new BusinessException("Farmer does not belong to this dealer");
        }
    }

    private void validateDealerInOrganization(Long organizationId, Long dealerId) {
        if (!dealerRepository.existsByOrganizationIdAndId(organizationId, dealerId)) {
            throw new BusinessException("Dealer does not exist in this organization");
        }
    }

    private void assertOwnDealerForScopedUser(Long dealerId) {
        Long scopedDealerId = SecurityUtils.currentPrincipal()
                .map(UserPrincipal::getDealerId).orElse(null);
        if (scopedDealerId != null && !scopedDealerId.equals(dealerId)) {
            throw new ForbiddenException("You can only manage vouchers for your own dealer");
        }
    }

    private void assertDealerAccess(Voucher voucher, Long organizationId) {
        UserPrincipal user = SecurityUtils.currentUser();
        if (user.getDealerId() != null && isDealerScoped(user, organizationId)
                && !user.getDealerId().equals(voucher.getDealerId())) {
            throw new ForbiddenException("You can only manage your own dealer's vouchers");
        }
    }

    private void assertReadAccess(Voucher voucher, Long organizationId) {
        UserPrincipal user = SecurityUtils.currentUser();
        if (user.getFarmerId() != null && !user.getFarmerId().equals(voucher.getFarmerId())) {
            throw new ForbiddenException("You can only access your own vouchers");
        }
        if (user.getDealerId() != null && isDealerScoped(user, organizationId)
                && !user.getDealerId().equals(voucher.getDealerId())) {
            throw new ForbiddenException("You can only access your own dealer's vouchers");
        }
    }

    /**
     * A DEALER-scoped user is limited to their own dealer's vouchers only in a
     * POULTRY_COMPANY organization; in a DEALER-type organization the whole
     * tenant is the dealer's business.
     */
    private boolean isDealerScoped(UserPrincipal user, Long organizationId) {
        if (user.getDealerId() == null) {
            return false;
        }
        return organizationRepository.findTypeById(organizationId)
                .map(type -> type == OrganizationType.POULTRY_COMPANY)
                .orElse(false);
    }
}
