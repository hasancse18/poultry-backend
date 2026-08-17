package com.poultrysaas.salelot.controller;

import com.poultrysaas.common.response.ApiResponse;
import com.poultrysaas.common.response.PageResponse;
import com.poultrysaas.salelot.dto.SaleLotCreateRequest;
import com.poultrysaas.salelot.dto.SaleLotResponse;
import com.poultrysaas.salelot.dto.SaleLotReversalRequest;
import com.poultrysaas.salelot.entity.BuyerType;
import com.poultrysaas.salelot.entity.SaleLotStatus;
import com.poultrysaas.salelot.service.SaleLotService;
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
@RequestMapping("/api/v1/sale-lots")
public class SaleLotController {

    private static final String READ_ROLES = "hasAnyRole('ORGANIZATION_ADMIN','MANAGER','ACCOUNTANT','DEALER','FARMER')";

    private final SaleLotService saleLotService;

    public SaleLotController(SaleLotService saleLotService) {
        this.saleLotService = saleLotService;
    }

    @PostMapping
    @PreAuthorize("@authorizationService.canRecordPoultrySale()")
    public ApiResponse<SaleLotResponse> create(@Valid @RequestBody SaleLotCreateRequest request) {
        return ApiResponse.ok("Poultry sale recorded", saleLotService.create(request));
    }

    @GetMapping
    @PreAuthorize(READ_ROLES)
    public ApiResponse<PageResponse<SaleLotResponse>> list(
            @RequestParam(required = false) Long batchId,
            @RequestParam(required = false) Long farmerId,
            @RequestParam(required = false) Long dealerId,
            @RequestParam(required = false) BuyerType buyerType,
            @RequestParam(required = false) SaleLotStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String sort) {
        return ApiResponse.ok(saleLotService.list(
                batchId, farmerId, dealerId, buyerType, status, page, size, sort));
    }

    @GetMapping("/{id}")
    @PreAuthorize(READ_ROLES)
    public ApiResponse<SaleLotResponse> get(@PathVariable Long id) {
        return ApiResponse.ok(saleLotService.get(id));
    }

    @PostMapping("/{id}/reverse")
    @PreAuthorize("@authorizationService.canRecordPoultrySale()")
    public ApiResponse<SaleLotResponse> reverse(@PathVariable Long id,
                                                @Valid @RequestBody SaleLotReversalRequest request) {
        return ApiResponse.ok("Sale lot reversed", saleLotService.reverse(id, request.reason()));
    }
}
