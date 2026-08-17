package com.poultrysaas.inventory.dto;

public record TransferResponse(
        InventoryResponse from,
        InventoryResponse to) {
}
