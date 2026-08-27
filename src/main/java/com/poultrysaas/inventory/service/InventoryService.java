package com.poultrysaas.inventory.service;

import com.poultrysaas.common.exception.BusinessException;
import com.poultrysaas.common.exception.ForbiddenException;
import com.poultrysaas.common.exception.InsufficientStockException;
import com.poultrysaas.common.exception.ResourceNotFoundException;
import com.poultrysaas.common.response.PageResponse;
import com.poultrysaas.common.security.SecurityUtils;
import com.poultrysaas.common.security.TenantAccessService;
import com.poultrysaas.common.security.UserPrincipal;
import com.poultrysaas.common.util.PageRequestBuilder;
import com.poultrysaas.dealer.entity.Dealer;
import com.poultrysaas.dealer.repository.DealerRepository;
import com.poultrysaas.inventory.dto.AdjustmentRequest;
import com.poultrysaas.inventory.dto.InventoryResponse;
import com.poultrysaas.inventory.dto.InventoryTransactionResponse;
import com.poultrysaas.inventory.dto.PurchaseRequest;
import com.poultrysaas.inventory.dto.ReturnRequest;
import com.poultrysaas.inventory.dto.TransferRequest;
import com.poultrysaas.inventory.dto.TransferResponse;
import com.poultrysaas.inventory.entity.Inventory;
import com.poultrysaas.inventory.entity.InventoryTransaction;
import com.poultrysaas.inventory.entity.InventoryTransactionType;
import com.poultrysaas.inventory.entity.StockPoint;
import com.poultrysaas.inventory.mapper.InventoryMapper;
import com.poultrysaas.inventory.repository.InventoryRepository;
import com.poultrysaas.inventory.repository.InventoryTransactionRepository;
import com.poultrysaas.organization.entity.OrganizationType;
import com.poultrysaas.organization.repository.OrganizationRepository;
import com.poultrysaas.product.entity.Product;
import com.poultrysaas.product.repository.ProductRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class InventoryService {

    private final InventoryRepository inventoryRepository;
    private final InventoryTransactionRepository transactionRepository;
    private final ProductRepository productRepository;
    private final DealerRepository dealerRepository;
    private final OrganizationRepository organizationRepository;
    private final InventoryMapper mapper;
    private final TenantAccessService tenantAccessService;

    public InventoryService(InventoryRepository inventoryRepository,
                            InventoryTransactionRepository transactionRepository,
                            ProductRepository productRepository,
                            DealerRepository dealerRepository,
                            OrganizationRepository organizationRepository,
                            InventoryMapper mapper,
                            TenantAccessService tenantAccessService) {
        this.inventoryRepository = inventoryRepository;
        this.transactionRepository = transactionRepository;
        this.productRepository = productRepository;
        this.dealerRepository = dealerRepository;
        this.organizationRepository = organizationRepository;
        this.mapper = mapper;
        this.tenantAccessService = tenantAccessService;
    }

    @Transactional(readOnly = true)
    public PageResponse<InventoryResponse> list(Long productId, StockPoint stockPoint, Long dealerId,
                                                int page, int size, String sort) {
        Long organizationId = tenantAccessService.requiredOrganizationId();
        UserPrincipal user = SecurityUtils.currentUser();
        if (isDealerScoped(user, organizationId)) {
            stockPoint = StockPoint.DEALER;
            dealerId = user.getDealerId();
        }
        Pageable pageable = PageRequestBuilder.build(page, size, sort, "id,desc");
        Page<Inventory> result = inventoryRepository.searchByOrganization(
                organizationId, productId, stockPoint, dealerId, pageable);
        return PageResponse.of(result.map(mapper::toResponse));
    }

    @Transactional(readOnly = true)
    public InventoryResponse get(Long id) {
        return mapper.toResponse(findScoped(id));
    }

    @Transactional
    public InventoryResponse purchase(PurchaseRequest request) {
        Long organizationId = tenantAccessService.requiredOrganizationId();
        Product product = lockProduct(organizationId, request.productId());
        ResolvedStock resolved = resolveStock(organizationId, request.stockPoint(), request.dealerId(), "dealerId");
        Inventory inventory = getOrCreateInventory(organizationId, product.getId(), resolved);
        BigDecimal newQuantity = inventory.getQuantity().add(request.quantity());
        inventory.setQuantity(newQuantity);
        recordTransaction(inventory, InventoryTransactionType.PURCHASE, request.quantity(),
                request.unitCost(), null, null, request.remarks());
        return mapper.toResponse(inventory);
    }

    @Transactional
    public TransferResponse transfer(TransferRequest request) {
        Long organizationId = tenantAccessService.requiredOrganizationId();
        OrganizationType orgType = organizationRepository.findTypeById(organizationId)
                .orElse(OrganizationType.POULTRY_COMPANY);
        if (orgType == OrganizationType.DEALER) {
            throw new BusinessException("Stock transfers are not available for independent dealers. Independent dealers purchase stock directly from suppliers into their inventory.");
        }
        Product product = lockProduct(organizationId, request.productId());
        ResolvedStock source = resolveStock(organizationId, request.fromStockPoint(), request.fromDealerId(), "fromDealerId");
        ResolvedStock destination = resolveStock(organizationId, request.toStockPoint(), request.toDealerId(), "toDealerId");
        if (source.stockPoint() == destination.stockPoint()
                && Objects.equals(source.dealerId(), destination.dealerId())) {
            throw new BusinessException("Source and destination stock must be different");
        }

        Inventory sourceInventory = getOrCreateInventory(organizationId, product.getId(), source);
        BigDecimal sourceNewQuantity = sourceInventory.getQuantity().subtract(request.quantity());
        if (sourceNewQuantity.signum() < 0) {
            throw new InsufficientStockException("Insufficient stock at source stock point");
        }
        sourceInventory.setQuantity(sourceNewQuantity);

        Inventory destinationInventory = getOrCreateInventory(organizationId, product.getId(), destination);
        destinationInventory.setQuantity(destinationInventory.getQuantity().add(request.quantity()));

        InventoryTransaction out = recordTransaction(sourceInventory, InventoryTransactionType.TRANSFER_OUT,
                request.quantity().negate(), null, "TRANSFER", null, request.remarks());
        recordTransaction(destinationInventory, InventoryTransactionType.TRANSFER_IN,
                request.quantity(), null, "TRANSFER", out.getId(), request.remarks());
        return mapper.toTransferResponse(sourceInventory, destinationInventory);
    }

    @Transactional
    public InventoryResponse adjust(AdjustmentRequest request) {
        if (request.quantity() == null || request.quantity().signum() == 0) {
            throw new BusinessException("Adjustment quantity must not be zero");
        }
        Long organizationId = tenantAccessService.requiredOrganizationId();
        Product product = lockProduct(organizationId, request.productId());
        ResolvedStock resolved = resolveStock(organizationId, request.stockPoint(), request.dealerId(), "dealerId");
        Inventory inventory = getOrCreateInventory(organizationId, product.getId(), resolved);
        BigDecimal newQuantity = inventory.getQuantity().add(request.quantity());
        if (newQuantity.signum() < 0) {
            throw new InsufficientStockException("Adjustment would drive stock below zero");
        }
        inventory.setQuantity(newQuantity);
        String remarks = request.reason() == null ? request.remarks()
                : request.reason() + (request.remarks() == null ? "" : " - " + request.remarks());
        recordTransaction(inventory, InventoryTransactionType.ADJUSTMENT, request.quantity(),
                null, null, null, remarks);
        return mapper.toResponse(inventory);
    }

    @Transactional
    public InventoryResponse returnStock(ReturnRequest request) {
        Long organizationId = tenantAccessService.requiredOrganizationId();
        Product product = lockProduct(organizationId, request.productId());
        ResolvedStock resolved = resolveStock(organizationId, request.stockPoint(), request.dealerId(), "dealerId");
        Inventory inventory = getOrCreateInventory(organizationId, product.getId(), resolved);
        inventory.setQuantity(inventory.getQuantity().add(request.quantity()));
        recordTransaction(inventory, InventoryTransactionType.RETURN, request.quantity(),
                null, null, null, request.remarks());
        return mapper.toResponse(inventory);
    }

    /**
     * Completes a farmer product return: increases the dealer's stock for the
     * product and records a RETURN inventory transaction referencing the return
     * request. Called from the return module inside its transaction so the
     * stock increase, inventory transaction and farmer ledger CREDIT are
     * atomic. Stock rows are serialized via the product row lock.
     */
    @Transactional
    public void creditReturnedStock(Long organizationId, Long dealerId, Long productId,
                                    BigDecimal quantity, Long returnRequestId, String remarks) {
        Product product = lockProduct(organizationId, productId);
        Inventory inventory = getOrCreateDealerInventory(organizationId, dealerId, product.getId());
        inventory.setQuantity(inventory.getQuantity().add(quantity));
        recordTransaction(inventory, InventoryTransactionType.RETURN, quantity,
                null, "RETURN", returnRequestId, remarks);
    }

    /**
     * Reverses a completed farmer product return: decreases the dealer's stock
     * for the product and records a REVERSAL inventory transaction referencing
     * the reversal return request. Called from the return module inside its
     * transaction so the stock decrease, inventory transaction and farmer
     * ledger DEBIT are atomic. Stock rows are serialized via the product row
     * lock; an already-consumed return is blocked.
     */
    @Transactional
    public void deductReturnedStock(Long organizationId, Long dealerId, Long productId,
                                    BigDecimal quantity, Long returnRequestId, String remarks) {
        Product product = lockProduct(organizationId, productId);
        Inventory inventory = getOrCreateDealerInventory(organizationId, dealerId, product.getId());
        BigDecimal newQuantity = inventory.getQuantity().subtract(quantity);
        if (newQuantity.signum() < 0) {
            throw new InsufficientStockException(
                    "Cannot reverse return: the returned stock has already been consumed");
        }
        inventory.setQuantity(newQuantity);
        recordTransaction(inventory, InventoryTransactionType.REVERSAL, quantity.negate(),
                null, "RETURN", returnRequestId, remarks);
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

    @Transactional(readOnly = true)
    public PageResponse<InventoryTransactionResponse> transactions(Long productId,
                                                                   InventoryTransactionType type,
                                                                   Long inventoryId,
                                                                   Long dealerId,
                                                                   int page, int size, String sort) {
        Long organizationId = tenantAccessService.requiredOrganizationId();
        UserPrincipal user = SecurityUtils.currentUser();
        if (isDealerScoped(user, organizationId)) {
            dealerId = user.getDealerId();
        }
        Pageable pageable = PageRequestBuilder.build(page, size, sort, "id,desc");
        Page<InventoryTransaction> result = transactionRepository.searchByOrganization(
                organizationId, productId, type, inventoryId, dealerId, pageable);
        return PageResponse.of(result.map(mapper::toResponse));
    }

    @Transactional(readOnly = true)
    public InventoryTransactionResponse getTransaction(Long id) {
        Long organizationId = tenantAccessService.requiredOrganizationId();
        InventoryTransaction transaction = transactionRepository.findByOrganizationIdAndId(organizationId, id)
                .orElseThrow(() -> new ResourceNotFoundException("Inventory transaction not found"));
        UserPrincipal user = SecurityUtils.currentUser();
        if (isDealerScoped(user, organizationId) && !user.getDealerId().equals(transaction.getDealerId())) {
            throw new ForbiddenException("You can only access your own dealer inventory transactions");
        }
        return mapper.toResponse(transaction);
    }

    private Inventory findScoped(Long id) {
        Long organizationId = tenantAccessService.requiredOrganizationId();
        Inventory inventory = inventoryRepository.findByOrganizationIdAndId(organizationId, id)
                .orElseThrow(() -> new ResourceNotFoundException("Inventory not found"));
        UserPrincipal user = SecurityUtils.currentUser();
        if (isDealerScoped(user, organizationId)
                && (inventory.getStockPoint() != StockPoint.DEALER
                || !user.getDealerId().equals(inventory.getDealerId()))) {
            throw new ForbiddenException("You can only access your own dealer inventory");
        }
        return inventory;
    }

    /**
     * In a POULTRY_COMPANY organization a DEALER-scoped user may only see their
     * own assigned dealer stock. In a DEALER-type organization the whole tenant
     * is the dealer's business, so its DEALER users see all organization stock.
     */
    private boolean isDealerScoped(UserPrincipal user, Long organizationId) {
        if (user.getDealerId() == null) {
            return false;
        }
        return organizationRepository.findTypeById(organizationId)
                .map(type -> type == OrganizationType.POULTRY_COMPANY)
                .orElse(false);
    }

    /**
     * Serializes all stock mutations for a product within the organization by
     * taking a pessimistic row lock on the product. Concurrent requests on the
     * same product queue here, which guarantees find-or-create races and
     * quantity checks cannot interleave. The DB unique partial indexes and the
     * {@code quantity >= 0} CHECK constraint remain the final backstops.
     */
    private Product lockProduct(Long organizationId, Long productId) {
        return productRepository.findByOrganizationIdAndIdForUpdate(organizationId, productId)
                .orElseThrow(() -> new BusinessException("Product does not exist in this organization"));
    }

    private ResolvedStock resolveStock(Long organizationId, StockPoint stockPoint, Long dealerId, String dealerField) {
        OrganizationType orgType = organizationRepository.findTypeById(organizationId)
                .orElse(OrganizationType.POULTRY_COMPANY);
        if (orgType == OrganizationType.DEALER) {
            Long resolvedDealerId = dealerId;
            if (resolvedDealerId == null) {
                UserPrincipal user = SecurityUtils.currentUser();
                resolvedDealerId = user.getDealerId();
                if (resolvedDealerId == null) {
                    resolvedDealerId = dealerRepository.findFirstByOrganizationId(organizationId)
                            .map(Dealer::getId)
                            .orElseThrow(() -> new BusinessException("No dealer profile found for this organization"));
                }
            }
            if (!dealerRepository.existsByOrganizationIdAndId(organizationId, resolvedDealerId)) {
                throw new BusinessException("Dealer does not exist in this organization");
            }
            return new ResolvedStock(StockPoint.DEALER, resolvedDealerId);
        }

        StockPoint resolved = stockPoint == null ? StockPoint.COMPANY : stockPoint;
        if (resolved == StockPoint.DEALER) {
            if (dealerId == null) {
                throw new BusinessException(dealerField + " is required for DEALER stock");
            }
            if (!dealerRepository.existsByOrganizationIdAndId(organizationId, dealerId)) {
                throw new BusinessException("Dealer does not exist in this organization");
            }
            return new ResolvedStock(resolved, dealerId);
        }
        if (dealerId != null) {
            throw new BusinessException(dealerField + " must be null for COMPANY stock");
        }
        return new ResolvedStock(resolved, null);
    }

    private Inventory getOrCreateInventory(Long organizationId, Long productId, ResolvedStock resolved) {
        Optional<Inventory> existing = resolved.stockPoint() == StockPoint.COMPANY
                ? inventoryRepository.findCompanyByOrganizationIdAndProductId(organizationId, productId)
                : inventoryRepository.findDealerByOrganizationIdAndProductIdAndDealerId(
                        organizationId, productId, resolved.dealerId());
        if (existing.isPresent()) {
            return existing.get();
        }
        Inventory inventory = new Inventory();
        inventory.setOrganizationId(organizationId);
        inventory.setProductId(productId);
        inventory.setStockPoint(resolved.stockPoint());
        inventory.setDealerId(resolved.dealerId());
        inventory.setQuantity(BigDecimal.ZERO);
        return inventoryRepository.save(inventory);
    }

    private InventoryTransaction recordTransaction(Inventory inventory, InventoryTransactionType type,
                                                   BigDecimal delta, BigDecimal unitCost,
                                                   String referenceType, Long referenceId, String remarks) {
        InventoryTransaction transaction = new InventoryTransaction();
        transaction.setOrganizationId(inventory.getOrganizationId());
        transaction.setProductId(inventory.getProductId());
        transaction.setInventoryId(inventory.getId());
        transaction.setDealerId(inventory.getDealerId());
        transaction.setType(type);
        transaction.setQuantity(delta);
        transaction.setUnitCost(unitCost);
        transaction.setBalanceAfter(inventory.getQuantity());
        transaction.setReferenceType(referenceType);
        transaction.setReferenceId(referenceId);
        transaction.setTransactionDate(Instant.now());
        transaction.setRemarks(remarks);
        return transactionRepository.save(transaction);
    }

    private record ResolvedStock(StockPoint stockPoint, Long dealerId) {
    }
}
