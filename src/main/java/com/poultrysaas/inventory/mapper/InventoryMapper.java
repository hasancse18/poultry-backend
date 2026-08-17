package com.poultrysaas.inventory.mapper;

import com.poultrysaas.inventory.dto.InventoryResponse;
import com.poultrysaas.inventory.dto.InventoryTransactionResponse;
import com.poultrysaas.inventory.dto.TransferResponse;
import com.poultrysaas.inventory.entity.Inventory;
import com.poultrysaas.inventory.entity.InventoryTransaction;
import org.springframework.stereotype.Component;

@Component
public class InventoryMapper {

    public InventoryResponse toResponse(Inventory inventory) {
        return new InventoryResponse(
                inventory.getId(),
                inventory.getOrganizationId(),
                inventory.getProductId(),
                inventory.getStockPoint(),
                inventory.getDealerId(),
                inventory.getQuantity(),
                inventory.getVersion(),
                inventory.getCreatedAt(),
                inventory.getUpdatedAt());
    }

    public InventoryTransactionResponse toResponse(InventoryTransaction transaction) {
        return new InventoryTransactionResponse(
                transaction.getId(),
                transaction.getOrganizationId(),
                transaction.getProductId(),
                transaction.getInventoryId(),
                transaction.getDealerId(),
                transaction.getType(),
                transaction.getQuantity(),
                transaction.getUnitCost(),
                transaction.getBalanceAfter(),
                transaction.getReferenceType(),
                transaction.getReferenceId(),
                transaction.getTransactionDate(),
                transaction.getRemarks(),
                transaction.getCreatedAt(),
                transaction.getUpdatedAt());
    }

    public TransferResponse toTransferResponse(Inventory from, Inventory to) {
        return new TransferResponse(toResponse(from), toResponse(to));
    }
}
