package com.poultrysaas.batch.controller;

import com.poultrysaas.batch.dto.BatchCreateRequest;
import com.poultrysaas.batch.dto.BatchResponse;
import com.poultrysaas.batch.dto.BatchUpdateRequest;
import com.poultrysaas.batch.dto.DailyRecordRequest;
import com.poultrysaas.batch.dto.DailyRecordResponse;
import com.poultrysaas.batch.entity.BatchStatus;
import com.poultrysaas.batch.service.FarmerBatchService;
import com.poultrysaas.common.response.ApiResponse;
import com.poultrysaas.common.response.PageResponse;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/batches")
public class BatchController {

    private static final String READ_ROLES = "hasAnyRole('ORGANIZATION_ADMIN','MANAGER','ACCOUNTANT','DEALER','FARMER')";

    private final FarmerBatchService batchService;

    public BatchController(FarmerBatchService batchService) {
        this.batchService = batchService;
    }

    @PostMapping
    @PreAuthorize("@authorizationService.canManageBatches()")
    public ApiResponse<BatchResponse> create(@Valid @RequestBody BatchCreateRequest request) {
        return ApiResponse.ok("Batch created", batchService.create(request));
    }

    @GetMapping
    @PreAuthorize(READ_ROLES)
    public ApiResponse<PageResponse<BatchResponse>> list(
            @RequestParam(required = false) Long dealerId,
            @RequestParam(required = false) Long farmerId,
            @RequestParam(required = false) BatchStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String sort) {
        return ApiResponse.ok(batchService.list(dealerId, farmerId, status, page, size, sort));
    }

    @GetMapping("/{id}")
    @PreAuthorize(READ_ROLES)
    public ApiResponse<BatchResponse> get(@PathVariable Long id) {
        return ApiResponse.ok(batchService.get(id));
    }

    @PutMapping("/{id}")
    @PreAuthorize("@authorizationService.canManageBatches()")
    public ApiResponse<BatchResponse> update(@PathVariable Long id,
                                             @Valid @RequestBody BatchUpdateRequest request) {
        return ApiResponse.ok("Batch updated", batchService.update(id, request));
    }

    @PostMapping("/{id}/entries")
    @PreAuthorize("@authorizationService.canManageDailyRecords()")
    public ApiResponse<DailyRecordResponse> createEntry(@PathVariable Long id,
                                                        @Valid @RequestBody DailyRecordRequest request) {
        return ApiResponse.ok("Daily record created", batchService.createDailyRecord(id, request));
    }

    @GetMapping("/{id}/entries")
    @PreAuthorize(READ_ROLES)
    public ApiResponse<PageResponse<DailyRecordResponse>> listEntries(
            @PathVariable Long id,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String sort) {
        return ApiResponse.ok(batchService.listDailyRecords(id, page, size, sort));
    }

    @PutMapping("/{id}/entries/{entryId}")
    @PreAuthorize("@authorizationService.canManageDailyRecords()")
    public ApiResponse<DailyRecordResponse> updateEntry(@PathVariable Long id,
                                                        @PathVariable Long entryId,
                                                        @Valid @RequestBody DailyRecordRequest request) {
        return ApiResponse.ok("Daily record updated", batchService.updateDailyRecord(id, entryId, request));
    }
}
