package com.poultrysaas.voucher.controller;

import com.poultrysaas.common.response.ApiResponse;
import com.poultrysaas.common.response.PageResponse;
import com.poultrysaas.voucher.dto.VoucherCreateRequest;
import com.poultrysaas.voucher.dto.VoucherResponse;
import com.poultrysaas.voucher.dto.VoucherReversalRequest;
import com.poultrysaas.voucher.dto.VoucherUpdateRequest;
import com.poultrysaas.voucher.entity.VoucherStatus;
import com.poultrysaas.voucher.service.VoucherService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/vouchers")
public class VoucherController {

    private static final String READ_ROLES = "hasAnyRole('ORGANIZATION_ADMIN','MANAGER','ACCOUNTANT','DEALER','FARMER')";

    private final VoucherService voucherService;

    public VoucherController(VoucherService voucherService) {
        this.voucherService = voucherService;
    }

    @PostMapping
    @PreAuthorize("@authorizationService.canManageVouchers()")
    public ApiResponse<VoucherResponse> create(
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @Valid @RequestBody VoucherCreateRequest request) {
        return ApiResponse.ok("Voucher created", voucherService.create(request, idempotencyKey));
    }

    @GetMapping
    @PreAuthorize(READ_ROLES)
    public ApiResponse<PageResponse<VoucherResponse>> list(
            @RequestParam(required = false) Long dealerId,
            @RequestParam(required = false) Long farmerId,
            @RequestParam(required = false) VoucherStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String sort) {
        return ApiResponse.ok(voucherService.list(dealerId, farmerId, status, page, size, sort));
    }

    @GetMapping("/{id}")
    @PreAuthorize(READ_ROLES)
    public ApiResponse<VoucherResponse> get(@PathVariable Long id) {
        return ApiResponse.ok(voucherService.get(id));
    }

    @PutMapping("/{id}")
    @PreAuthorize("@authorizationService.canManageVouchers()")
    public ApiResponse<VoucherResponse> update(@PathVariable Long id,
                                               @Valid @RequestBody VoucherUpdateRequest request) {
        return ApiResponse.ok("Voucher updated", voucherService.update(id, request));
    }

    @PostMapping("/{id}/confirm")
    @PreAuthorize("@authorizationService.canManageVouchers()")
    public ApiResponse<VoucherResponse> confirm(@PathVariable Long id) {
        return ApiResponse.ok("Voucher confirmed", voucherService.confirm(id));
    }

    @PostMapping("/{id}/post")
    @PreAuthorize("@authorizationService.canManageVouchers()")
    public ApiResponse<VoucherResponse> post(@PathVariable Long id) {
        return ApiResponse.ok("Voucher posted", voucherService.post(id));
    }

    @PostMapping("/{id}/cancel")
    @PreAuthorize("@authorizationService.canManageVouchers()")
    public ApiResponse<VoucherResponse> cancel(@PathVariable Long id) {
        return ApiResponse.ok("Voucher cancelled", voucherService.cancel(id));
    }

    @PostMapping("/{id}/reverse")
    @PreAuthorize("@authorizationService.canManageVouchers()")
    public ApiResponse<VoucherResponse> reverse(@PathVariable Long id,
                                                @Valid @RequestBody VoucherReversalRequest request) {
        return ApiResponse.ok("Voucher reversed", voucherService.reverse(id, request.reason()));
    }
}
