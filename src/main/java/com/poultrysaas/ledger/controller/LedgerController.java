package com.poultrysaas.ledger.controller;

import com.poultrysaas.common.response.ApiResponse;
import com.poultrysaas.common.response.PageResponse;
import com.poultrysaas.ledger.dto.LedgerEntryResponse;
import com.poultrysaas.ledger.dto.OutstandingResponse;
import com.poultrysaas.ledger.service.LedgerService;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/farmers/{farmerId}")
public class LedgerController {

    private static final String READ_ROLES = "hasAnyRole('ORGANIZATION_ADMIN','MANAGER','ACCOUNTANT','DEALER','FARMER')";

    private final LedgerService ledgerService;

    public LedgerController(LedgerService ledgerService) {
        this.ledgerService = ledgerService;
    }

    @GetMapping("/ledger")
    @PreAuthorize(READ_ROLES)
    public ApiResponse<PageResponse<LedgerEntryResponse>> ledger(
            @PathVariable Long farmerId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String sort) {
        return ApiResponse.ok(ledgerService.ledger(farmerId, page, size, sort));
    }

    @GetMapping("/statement")
    @PreAuthorize(READ_ROLES)
    public ApiResponse<List<LedgerEntryResponse>> statement(@PathVariable Long farmerId) {
        return ApiResponse.ok(ledgerService.statement(farmerId));
    }

    @GetMapping("/outstanding")
    @PreAuthorize(READ_ROLES)
    public ApiResponse<OutstandingResponse> outstanding(@PathVariable Long farmerId) {
        return ApiResponse.ok(ledgerService.outstanding(farmerId));
    }
}
