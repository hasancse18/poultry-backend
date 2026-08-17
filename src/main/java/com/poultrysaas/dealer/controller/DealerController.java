package com.poultrysaas.dealer.controller;

import com.poultrysaas.common.entity.Status;
import com.poultrysaas.common.response.ApiResponse;
import com.poultrysaas.common.response.PageResponse;
import com.poultrysaas.dealer.dto.DealerCreateRequest;
import com.poultrysaas.dealer.dto.DealerResponse;
import com.poultrysaas.dealer.dto.DealerUpdateRequest;
import com.poultrysaas.dealer.service.DealerService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/dealers")
public class DealerController {

    private final DealerService dealerService;

    public DealerController(DealerService dealerService) {
        this.dealerService = dealerService;
    }

    @PostMapping
    @PreAuthorize("@authorizationService.canManageDealers()")
    public ApiResponse<DealerResponse> create(@Valid @RequestBody DealerCreateRequest request) {
        return ApiResponse.ok("Dealer created", dealerService.create(request));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ORGANIZATION_ADMIN','MANAGER','ACCOUNTANT','DEALER')")
    public ApiResponse<PageResponse<DealerResponse>> list(
            @RequestParam(defaultValue = "") String search,
            @RequestParam(required = false) Status status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String sort) {
        return ApiResponse.ok(dealerService.list(search, status, page, size, sort));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ORGANIZATION_ADMIN','MANAGER','ACCOUNTANT','DEALER')")
    public ApiResponse<DealerResponse> get(@PathVariable Long id) {
        return ApiResponse.ok(dealerService.get(id));
    }

    @PutMapping("/{id}")
    @PreAuthorize("@authorizationService.canManageDealers()")
    public ApiResponse<DealerResponse> update(@PathVariable Long id,
                                              @Valid @RequestBody DealerUpdateRequest request) {
        return ApiResponse.ok("Dealer updated", dealerService.update(id, request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("@authorizationService.canManageDealers()")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        dealerService.delete(id);
        return ApiResponse.ok("Dealer deactivated", null);
    }
}
