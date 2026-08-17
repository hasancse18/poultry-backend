package com.poultrysaas.farmer.controller;

import com.poultrysaas.common.entity.Status;
import com.poultrysaas.common.response.ApiResponse;
import com.poultrysaas.common.response.PageResponse;
import com.poultrysaas.farmer.dto.FarmerCreateRequest;
import com.poultrysaas.farmer.dto.FarmerResponse;
import com.poultrysaas.farmer.dto.FarmerUpdateRequest;
import com.poultrysaas.farmer.service.FarmerService;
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
@RequestMapping("/api/v1/farmers")
public class FarmerController {

    private final FarmerService farmerService;

    public FarmerController(FarmerService farmerService) {
        this.farmerService = farmerService;
    }

    @PostMapping
    @PreAuthorize("@authorizationService.canManageFarmers()")
    public ApiResponse<FarmerResponse> create(@Valid @RequestBody FarmerCreateRequest request) {
        return ApiResponse.ok("Farmer created", farmerService.create(request));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ORGANIZATION_ADMIN','MANAGER','ACCOUNTANT','DEALER','FARMER')")
    public ApiResponse<PageResponse<FarmerResponse>> list(
            @RequestParam(required = false) Long dealerId,
            @RequestParam(defaultValue = "") String search,
            @RequestParam(required = false) Status status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String sort) {
        return ApiResponse.ok(farmerService.list(dealerId, search, status, page, size, sort));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ORGANIZATION_ADMIN','MANAGER','ACCOUNTANT','DEALER','FARMER')")
    public ApiResponse<FarmerResponse> get(@PathVariable Long id) {
        return ApiResponse.ok(farmerService.get(id));
    }

    @PutMapping("/{id}")
    @PreAuthorize("@authorizationService.canManageFarmers()")
    public ApiResponse<FarmerResponse> update(@PathVariable Long id,
                                              @Valid @RequestBody FarmerUpdateRequest request) {
        return ApiResponse.ok("Farmer updated", farmerService.update(id, request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("@authorizationService.canManageFarmers()")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        farmerService.delete(id);
        return ApiResponse.ok("Farmer deactivated", null);
    }
}
