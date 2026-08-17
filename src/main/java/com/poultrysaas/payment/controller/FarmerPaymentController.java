package com.poultrysaas.payment.controller;

import com.poultrysaas.common.response.ApiResponse;
import com.poultrysaas.common.response.PageResponse;
import com.poultrysaas.payment.dto.PaymentCreateRequest;
import com.poultrysaas.payment.dto.PaymentReversalRequest;
import com.poultrysaas.payment.dto.PaymentResponse;
import com.poultrysaas.payment.service.PaymentService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/farmers/{farmerId}/payments")
public class FarmerPaymentController {

    private static final String READ_ROLES = "hasAnyRole('ORGANIZATION_ADMIN','MANAGER','ACCOUNTANT','DEALER','FARMER')";

    private final PaymentService paymentService;

    public FarmerPaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping
    @PreAuthorize("@authorizationService.canManagePayments()")
    public ApiResponse<PaymentResponse> create(@PathVariable Long farmerId,
                                               @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
                                               @Valid @RequestBody PaymentCreateRequest request) {
        return ApiResponse.ok("Payment recorded", paymentService.create(farmerId, request, idempotencyKey));
    }

    @PostMapping("/{paymentId}/reverse")
    @PreAuthorize("@authorizationService.canManagePayments()")
    public ApiResponse<PaymentResponse> reverse(@PathVariable Long farmerId,
                                                @PathVariable Long paymentId,
                                                @Valid @RequestBody PaymentReversalRequest request) {
        return ApiResponse.ok("Payment reversed", paymentService.reverse(farmerId, paymentId, request.reason()));
    }

    @GetMapping
    @PreAuthorize(READ_ROLES)
    public ApiResponse<PageResponse<PaymentResponse>> list(
            @PathVariable Long farmerId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String sort) {
        return ApiResponse.ok(paymentService.list(farmerId, page, size, sort));
    }
}
