package com.poultrysaas.returns.controller;

import com.poultrysaas.common.response.ApiResponse;
import com.poultrysaas.common.response.PageResponse;
import com.poultrysaas.returns.dto.ReturnCreateRequest;
import com.poultrysaas.returns.dto.ReturnResponse;
import com.poultrysaas.returns.dto.ReturnReversalRequest;
import com.poultrysaas.returns.entity.ReturnStatus;
import com.poultrysaas.returns.service.ReturnService;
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
@RequestMapping("/api/v1/returns")
public class ReturnController {

    private static final String READ_ROLES = "hasAnyRole('ORGANIZATION_ADMIN','MANAGER','ACCOUNTANT','DEALER','FARMER')";

    private final ReturnService returnService;

    public ReturnController(ReturnService returnService) {
        this.returnService = returnService;
    }

    @PostMapping
    @PreAuthorize("@authorizationService.canCreateReturn()")
    public ApiResponse<ReturnResponse> create(@Valid @RequestBody ReturnCreateRequest request) {
        return ApiResponse.ok("Return request created", returnService.create(request));
    }

    @GetMapping
    @PreAuthorize(READ_ROLES)
    public ApiResponse<PageResponse<ReturnResponse>> list(
            @RequestParam(required = false) Long farmerId,
            @RequestParam(required = false) Long dealerId,
            @RequestParam(required = false) ReturnStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String sort) {
        return ApiResponse.ok(returnService.list(farmerId, dealerId, status, page, size, sort));
    }

    @GetMapping("/{id}")
    @PreAuthorize(READ_ROLES)
    public ApiResponse<ReturnResponse> get(@PathVariable Long id) {
        return ApiResponse.ok(returnService.get(id));
    }

    @PostMapping("/{id}/approve")
    @PreAuthorize("@authorizationService.canManageReturns()")
    public ApiResponse<ReturnResponse> approve(@PathVariable Long id) {
        return ApiResponse.ok("Return approved", returnService.approve(id));
    }

    @PostMapping("/{id}/reject")
    @PreAuthorize("@authorizationService.canManageReturns()")
    public ApiResponse<ReturnResponse> reject(@PathVariable Long id) {
        return ApiResponse.ok("Return rejected", returnService.reject(id));
    }

    @PostMapping("/{id}/cancel")
    @PreAuthorize("@authorizationService.canManageReturns()")
    public ApiResponse<ReturnResponse> cancel(@PathVariable Long id) {
        return ApiResponse.ok("Return cancelled", returnService.cancel(id));
    }

    @PostMapping("/{id}/complete")
    @PreAuthorize("@authorizationService.canManageReturns()")
    public ApiResponse<ReturnResponse> complete(@PathVariable Long id) {
        return ApiResponse.ok("Return completed", returnService.complete(id));
    }

    @PostMapping("/{id}/reverse")
    @PreAuthorize("@authorizationService.canManageReturns()")
    public ApiResponse<ReturnResponse> reverse(@PathVariable Long id,
                                               @Valid @RequestBody ReturnReversalRequest request) {
        return ApiResponse.ok("Return reversed", returnService.reverse(id, request.reason()));
    }
}
