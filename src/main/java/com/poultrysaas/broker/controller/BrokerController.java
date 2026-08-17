package com.poultrysaas.broker.controller;

import com.poultrysaas.broker.dto.BrokerCreateRequest;
import com.poultrysaas.broker.dto.BrokerLedgerEntryResponse;
import com.poultrysaas.broker.dto.BrokerOutstandingResponse;
import com.poultrysaas.broker.dto.BrokerPaymentCreateRequest;
import com.poultrysaas.broker.dto.BrokerPaymentResponse;
import com.poultrysaas.broker.dto.BrokerPaymentReversalRequest;
import com.poultrysaas.broker.dto.BrokerResponse;
import com.poultrysaas.broker.dto.BrokerSaleRequest;
import com.poultrysaas.broker.dto.BrokerSaleResponse;
import com.poultrysaas.broker.dto.BrokerSaleReversalRequest;
import com.poultrysaas.broker.dto.BrokerUpdateRequest;
import com.poultrysaas.broker.service.BrokerService;
import com.poultrysaas.common.entity.Status;
import com.poultrysaas.common.response.ApiResponse;
import com.poultrysaas.common.response.PageResponse;
import jakarta.validation.Valid;
import java.util.List;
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
@RequestMapping("/api/v1/brokers")
public class BrokerController {

    private static final String READ_ROLES = "hasAnyRole('ORGANIZATION_ADMIN','MANAGER','ACCOUNTANT','DEALER','FARMER')";

    private final BrokerService brokerService;

    public BrokerController(BrokerService brokerService) {
        this.brokerService = brokerService;
    }

    @PostMapping
    @PreAuthorize("@authorizationService.canManageBrokers()")
    public ApiResponse<BrokerResponse> create(@Valid @RequestBody BrokerCreateRequest request) {
        return ApiResponse.ok("Broker created", brokerService.createBroker(request));
    }

    @GetMapping
    @PreAuthorize(READ_ROLES)
    public ApiResponse<PageResponse<BrokerResponse>> list(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Status status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String sort) {
        return ApiResponse.ok(brokerService.listBrokers(search, status, page, size, sort));
    }

    @GetMapping("/{id}")
    @PreAuthorize(READ_ROLES)
    public ApiResponse<BrokerResponse> get(@PathVariable Long id) {
        return ApiResponse.ok(brokerService.getBroker(id));
    }

    @PutMapping("/{id}")
    @PreAuthorize("@authorizationService.canManageBrokers()")
    public ApiResponse<BrokerResponse> update(@PathVariable Long id,
                                              @Valid @RequestBody BrokerUpdateRequest request) {
        return ApiResponse.ok("Broker updated", brokerService.updateBroker(id, request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("@authorizationService.canManageBrokers()")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        brokerService.deleteBroker(id);
        return ApiResponse.ok("Broker deleted", null);
    }

    @PostMapping("/{id}/sales")
    @PreAuthorize("@authorizationService.canSellPoultryLots()")
    public ApiResponse<List<BrokerSaleResponse>> sell(@PathVariable Long id,
                                                      @Valid @RequestBody BrokerSaleRequest request) {
        return ApiResponse.ok("Lots sold to broker", brokerService.sellLots(id, request));
    }

    @GetMapping("/{id}/purchases")
    @PreAuthorize(READ_ROLES)
    public ApiResponse<PageResponse<BrokerSaleResponse>> purchases(
            @PathVariable Long id,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String sort) {
        return ApiResponse.ok(brokerService.purchases(id, page, size, sort));
    }

    @PostMapping("/{id}/sales/{saleId}/reverse")
    @PreAuthorize("@authorizationService.canSellPoultryLots()")
    public ApiResponse<BrokerSaleResponse> reverseSale(@PathVariable Long id,
                                                       @PathVariable Long saleId,
                                                       @Valid @RequestBody BrokerSaleReversalRequest request) {
        return ApiResponse.ok("Broker sale reversed", brokerService.reverseSale(id, saleId, request.reason()));
    }

    @GetMapping("/{id}/ledger")
    @PreAuthorize(READ_ROLES)
    public ApiResponse<PageResponse<BrokerLedgerEntryResponse>> ledger(
            @PathVariable Long id,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String sort) {
        return ApiResponse.ok(brokerService.ledger(id, page, size, sort));
    }

    @GetMapping("/{id}/statement")
    @PreAuthorize(READ_ROLES)
    public ApiResponse<List<BrokerLedgerEntryResponse>> statement(@PathVariable Long id) {
        return ApiResponse.ok(brokerService.statement(id));
    }

    @GetMapping("/{id}/outstanding")
    @PreAuthorize(READ_ROLES)
    public ApiResponse<BrokerOutstandingResponse> outstanding(@PathVariable Long id) {
        return ApiResponse.ok(brokerService.outstanding(id));
    }

    @PostMapping("/{id}/payments")
    @PreAuthorize("@authorizationService.canManagePayments()")
    public ApiResponse<BrokerPaymentResponse> createPayment(
            @PathVariable Long id,
            @Valid @RequestBody BrokerPaymentCreateRequest request) {
        return ApiResponse.ok("Broker payment recorded", brokerService.createPayment(id, request));
    }

    @GetMapping("/{id}/payments")
    @PreAuthorize(READ_ROLES)
    public ApiResponse<PageResponse<BrokerPaymentResponse>> listPayments(
            @PathVariable Long id,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String sort) {
        return ApiResponse.ok(brokerService.listPayments(id, page, size, sort));
    }

    @PostMapping("/{id}/payments/{paymentId}/reverse")
    @PreAuthorize("@authorizationService.canManagePayments()")
    public ApiResponse<BrokerPaymentResponse> reversePayment(@PathVariable Long id,
                                                             @PathVariable Long paymentId,
                                                             @Valid @RequestBody BrokerPaymentReversalRequest request) {
        return ApiResponse.ok("Broker payment reversed",
                brokerService.reversePayment(id, paymentId, request.reason()));
    }
}
