package com.poultrysaas.inventory.controller;

import com.poultrysaas.common.response.ApiResponse;
import com.poultrysaas.common.response.PageResponse;
import com.poultrysaas.inventory.dto.AdjustmentRequest;
import com.poultrysaas.inventory.dto.InventoryResponse;
import com.poultrysaas.inventory.dto.InventoryTransactionResponse;
import com.poultrysaas.inventory.dto.PurchaseRequest;
import com.poultrysaas.inventory.dto.ReturnRequest;
import com.poultrysaas.inventory.dto.TransferRequest;
import com.poultrysaas.inventory.dto.TransferResponse;
import com.poultrysaas.inventory.entity.InventoryTransactionType;
import com.poultrysaas.inventory.entity.StockPoint;
import com.poultrysaas.inventory.service.InventoryService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/inventory")
public class InventoryController {

    private final InventoryService inventoryService;

    public InventoryController(InventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ORGANIZATION_ADMIN','MANAGER','ACCOUNTANT','DEALER')")
    public ApiResponse<PageResponse<InventoryResponse>> list(
            @RequestParam(required = false) Long productId,
            @RequestParam(required = false) StockPoint stockPoint,
            @RequestParam(required = false) Long dealerId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String sort) {
        return ApiResponse.ok(inventoryService.list(productId, stockPoint, dealerId, page, size, sort));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ORGANIZATION_ADMIN','MANAGER','ACCOUNTANT','DEALER')")
    public ApiResponse<InventoryResponse> get(@PathVariable Long id) {
        return ApiResponse.ok(inventoryService.get(id));
    }

    @PostMapping("/purchase")
    @PreAuthorize("@authorizationService.canManageInventory()")
    public ApiResponse<InventoryResponse> purchase(@Valid @RequestBody PurchaseRequest request) {
        return ApiResponse.ok("Stock purchased", inventoryService.purchase(request));
    }

    @PostMapping("/transfer")
    @PreAuthorize("@authorizationService.canManageInventory()")
    public ApiResponse<TransferResponse> transfer(@Valid @RequestBody TransferRequest request) {
        return ApiResponse.ok("Stock transferred", inventoryService.transfer(request));
    }

    @PostMapping("/adjustment")
    @PreAuthorize("@authorizationService.canManageInventory()")
    public ApiResponse<InventoryResponse> adjustment(@Valid @RequestBody AdjustmentRequest request) {
        return ApiResponse.ok("Stock adjusted", inventoryService.adjust(request));
    }

    @PostMapping("/return")
    @PreAuthorize("@authorizationService.canManageInventory()")
    public ApiResponse<InventoryResponse> returnStock(@Valid @RequestBody ReturnRequest request) {
        return ApiResponse.ok("Stock returned", inventoryService.returnStock(request));
    }

    @GetMapping("/transactions")
    @PreAuthorize("hasAnyRole('ORGANIZATION_ADMIN','MANAGER','ACCOUNTANT','DEALER')")
    public ApiResponse<PageResponse<InventoryTransactionResponse>> transactions(
            @RequestParam(required = false) Long productId,
            @RequestParam(required = false) InventoryTransactionType type,
            @RequestParam(required = false) Long inventoryId,
            @RequestParam(required = false) Long dealerId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String sort) {
        return ApiResponse.ok(inventoryService.transactions(productId, type, inventoryId, dealerId, page, size, sort));
    }

    @GetMapping("/transactions/{id}")
    @PreAuthorize("hasAnyRole('ORGANIZATION_ADMIN','MANAGER','ACCOUNTANT','DEALER')")
    public ApiResponse<InventoryTransactionResponse> getTransaction(@PathVariable Long id) {
        return ApiResponse.ok(inventoryService.getTransaction(id));
    }
}
