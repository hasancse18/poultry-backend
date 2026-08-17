package com.poultrysaas.common;

import com.poultrysaas.common.exception.ResourceNotFoundException;
import com.poultrysaas.common.response.ApiResponse;
import com.poultrysaas.common.security.TenantAccessService;
import com.poultrysaas.dealer.entity.Dealer;
import com.poultrysaas.dealer.repository.DealerRepository;
import com.poultrysaas.farmer.entity.Farmer;
import com.poultrysaas.farmer.repository.FarmerRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Test-only endpoints that exercise the real tenant/dealer/farmer scope
 * enforcement through the full security stack.
 */
@RestController
@RequestMapping("/test-scope")
public class TestScopeController {

    private final DealerRepository dealerRepository;
    private final FarmerRepository farmerRepository;
    private final TenantAccessService tenantAccessService;

    public TestScopeController(DealerRepository dealerRepository, FarmerRepository farmerRepository,
                               TenantAccessService tenantAccessService) {
        this.dealerRepository = dealerRepository;
        this.farmerRepository = farmerRepository;
        this.tenantAccessService = tenantAccessService;
    }

    @GetMapping("/dealer/{dealerId}")
    public ApiResponse<String> checkDealer(@PathVariable Long dealerId) {
        Dealer dealer = dealerRepository
                .findByOrganizationIdAndId(tenantAccessService.requiredOrganizationId(), dealerId)
                .orElseThrow(() -> new ResourceNotFoundException("Dealer not found"));
        tenantAccessService.assertDealerAccess(dealer.getId());
        return ApiResponse.ok("ok");
    }

    @GetMapping("/farmer/{farmerId}")
    public ApiResponse<String> checkFarmer(@PathVariable Long farmerId) {
        Farmer farmer = farmerRepository
                .findByOrganizationIdAndId(tenantAccessService.requiredOrganizationId(), farmerId)
                .orElseThrow(() -> new ResourceNotFoundException("Farmer not found"));
        tenantAccessService.assertFarmerAccess(farmer.getId(), farmer.getDealerId());
        return ApiResponse.ok("ok");
    }
}
