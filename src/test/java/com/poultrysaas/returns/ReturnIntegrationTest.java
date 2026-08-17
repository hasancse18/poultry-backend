package com.poultrysaas.returns;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.poultrysaas.common.AbstractIntegrationTest;
import com.poultrysaas.dealer.entity.Dealer;
import com.poultrysaas.farmer.entity.Farmer;
import com.poultrysaas.inventory.entity.Inventory;
import com.poultrysaas.inventory.entity.InventoryTransaction;
import com.poultrysaas.inventory.entity.InventoryTransactionType;
import com.poultrysaas.inventory.repository.InventoryRepository;
import com.poultrysaas.inventory.repository.InventoryTransactionRepository;
import com.poultrysaas.ledger.entity.LedgerEntry;
import com.poultrysaas.ledger.entity.LedgerEntryType;
import com.poultrysaas.ledger.repository.LedgerEntryRepository;
import com.poultrysaas.organization.entity.Organization;
import com.poultrysaas.product.entity.Product;
import com.poultrysaas.productcategory.entity.ProductCategory;
import com.poultrysaas.returns.repository.ReturnRequestRepository;
import com.poultrysaas.user.entity.User;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;

class ReturnIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private ReturnRequestRepository returnRequestRepository;

    @Autowired
    private InventoryRepository inventoryRepository;

    @Autowired
    private InventoryTransactionRepository transactionRepository;

    @Autowired
    private LedgerEntryRepository ledgerEntryRepository;

    private long createReturn(String token, Long farmerId, long productId, String quantity,
                              String unitPrice) throws Exception {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("productId", productId);
        item.put("quantity", quantity);
        item.put("unitPrice", unitPrice);
        item.put("reason", "Damaged goods");
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("farmerId", farmerId);
        body.put("returnDate", "2026-08-01");
        body.put("items", List.of(item));
        String response = performAuthed(post("/api/v1/returns")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)), token)
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).path("data").path("id").asLong();
    }

    @Test
    void returnLifecycleFromPendingToCompleted() throws Exception {
        Organization org = fixtures.organization("Return Life Org");
        Dealer dealer = fixtures.dealer(org.getId(), "RL Dealer");
        Farmer farmer = fixtures.farmer(org.getId(), dealer.getId(), "RL Farmer");
        User admin = fixtures.user(org.getId(), "RL Admin", "ORGANIZATION_ADMIN");
        String token = loginToken(admin.getUsername(), fixtures.password());
        ProductCategory category = fixtures.category(org.getId(), "Feed", "FEED");
        Product product = fixtures.product(org.getId(), category.getId(), "RL Feed", "RL-FEED");

        long returnId = createReturn(token, farmer.getId(), product.getId(), "50.00", "100.00");

        getAuthed(token, "/api/v1/returns/" + returnId)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("PENDING"))
                .andExpect(jsonPath("$.data.returnNumber", startsWith("RN-")))
                .andExpect(jsonPath("$.data.totalAmount").value(5000.00));

        performAuthed(post("/api/v1/returns/" + returnId + "/approve"), token)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("APPROVED"));

        performAuthed(post("/api/v1/returns/" + returnId + "/complete"), token)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("COMPLETED"));

        Inventory dealerStock = inventoryRepository
                .findDealerByOrganizationIdAndProductIdAndDealerId(org.getId(), product.getId(), dealer.getId())
                .orElseThrow();
        assertThat(dealerStock.getQuantity()).isEqualByComparingTo("50.00");

        List<InventoryTransaction> transactions = transactionRepository.findAll().stream()
                .filter(t -> t.getOrganizationId().equals(org.getId()))
                .toList();
        assertThat(transactions).hasSize(1);
        assertThat(transactions.get(0).getType()).isEqualTo(InventoryTransactionType.RETURN);
        assertThat(transactions.get(0).getReferenceType()).isEqualTo("RETURN");
        assertThat(transactions.get(0).getReferenceId()).isEqualTo(returnId);

        List<LedgerEntry> entries = ledgerEntryRepository.findAll().stream()
                .filter(e -> e.getOrganizationId().equals(org.getId()))
                .toList();
        assertThat(entries).hasSize(1);
        assertThat(entries.get(0).getEntryType()).isEqualTo(LedgerEntryType.CREDIT);
        assertThat(entries.get(0).getAmount()).isEqualByComparingTo("5000.00");
        assertThat(entries.get(0).getReturnRequestId()).isEqualTo(returnId);
    }

    @Test
    void completingTwiceIsRejectedAndStockNotDoubled() throws Exception {
        Organization org = fixtures.organization("Double Return Org");
        Dealer dealer = fixtures.dealer(org.getId(), "DR Dealer");
        Farmer farmer = fixtures.farmer(org.getId(), dealer.getId(), "DR Farmer");
        User admin = fixtures.user(org.getId(), "DR Admin", "ORGANIZATION_ADMIN");
        String token = loginToken(admin.getUsername(), fixtures.password());
        ProductCategory category = fixtures.category(org.getId(), "Feed", "FEED");
        Product product = fixtures.product(org.getId(), category.getId(), "DR Feed", "DR-FEED");

        long returnId = createReturn(token, farmer.getId(), product.getId(), "50.00", "100.00");
        performAuthed(post("/api/v1/returns/" + returnId + "/approve"), token)
                .andExpect(status().isOk());
        performAuthed(post("/api/v1/returns/" + returnId + "/complete"), token)
                .andExpect(status().isOk());

        performAuthed(post("/api/v1/returns/" + returnId + "/complete"), token)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BUSINESS_ERROR"));

        Inventory dealerStock = inventoryRepository
                .findDealerByOrganizationIdAndProductIdAndDealerId(org.getId(), product.getId(), dealer.getId())
                .orElseThrow();
        assertThat(dealerStock.getQuantity()).isEqualByComparingTo("50.00");
        assertThat(transactionRepository.findAll()).hasSize(1);
        assertThat(ledgerEntryRepository.findAll()).hasSize(1);
    }

    @Test
    void rejectAndCancelLeaveReturnUncompleted() throws Exception {
        Organization org = fixtures.organization("Reject Org");
        Dealer dealer = fixtures.dealer(org.getId(), "RJ Dealer");
        Farmer farmer = fixtures.farmer(org.getId(), dealer.getId(), "RJ Farmer");
        User admin = fixtures.user(org.getId(), "RJ Admin", "ORGANIZATION_ADMIN");
        String token = loginToken(admin.getUsername(), fixtures.password());
        ProductCategory category = fixtures.category(org.getId(), "Feed", "FEED");
        Product product = fixtures.product(org.getId(), category.getId(), "RJ Feed", "RJ-FEED");

        long rejected = createReturn(token, farmer.getId(), product.getId(), "10.00", "100.00");
        performAuthed(post("/api/v1/returns/" + rejected + "/reject"), token)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("REJECTED"));
        performAuthed(post("/api/v1/returns/" + rejected + "/complete"), token)
                .andExpect(status().isBadRequest());

        long cancelled = createReturn(token, farmer.getId(), product.getId(), "20.00", "100.00");
        performAuthed(post("/api/v1/returns/" + cancelled + "/cancel"), token)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("CANCELLED"));

        assertThat(inventoryRepository.findAll()).isEmpty();
        assertThat(ledgerEntryRepository.findAll()).isEmpty();
    }

    @Test
    void approveRequiresPendingStatus() throws Exception {
        Organization org = fixtures.organization("Approve Guard Org");
        Dealer dealer = fixtures.dealer(org.getId(), "AG Dealer");
        Farmer farmer = fixtures.farmer(org.getId(), dealer.getId(), "AG Farmer");
        User admin = fixtures.user(org.getId(), "AG Admin", "ORGANIZATION_ADMIN");
        String token = loginToken(admin.getUsername(), fixtures.password());
        ProductCategory category = fixtures.category(org.getId(), "Feed", "FEED");
        Product product = fixtures.product(org.getId(), category.getId(), "AG Feed", "AG-FEED");

        long returnId = createReturn(token, farmer.getId(), product.getId(), "10.00", "100.00");
        performAuthed(post("/api/v1/returns/" + returnId + "/approve"), token)
                .andExpect(status().isOk());
        performAuthed(post("/api/v1/returns/" + returnId + "/approve"), token)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BUSINESS_ERROR"));
    }

    @Test
    void createRejectsProductOutsideTenant() throws Exception {
        Organization org = fixtures.organization("Return Cross Org");
        Dealer dealer = fixtures.dealer(org.getId(), "RC Dealer");
        Farmer farmer = fixtures.farmer(org.getId(), dealer.getId(), "RC Farmer");
        User admin = fixtures.user(org.getId(), "RC Admin", "ORGANIZATION_ADMIN");
        String token = loginToken(admin.getUsername(), fixtures.password());
        Organization otherOrg = fixtures.organization("Other Org");
        ProductCategory otherCategory = fixtures.category(otherOrg.getId(), "Other Feed", "OF");
        Product otherProduct = fixtures.product(otherOrg.getId(), otherCategory.getId(), "Other Product", "OTP");

        Map<String, Object> item = new LinkedHashMap<>();
        item.put("productId", otherProduct.getId());
        item.put("quantity", "10.00");
        item.put("unitPrice", "100.00");
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("farmerId", farmer.getId());
        body.put("returnDate", "2026-08-01");
        body.put("items", List.of(item));
        performAuthed(post("/api/v1/returns")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)), token)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BUSINESS_ERROR"));
        assertThat(returnRequestRepository.findAll()).isEmpty();
    }

    @Test
    void farmerSeesOnlyOwnReturnsAndManagesReturnRequiresRole() throws Exception {
        Organization org = fixtures.organization("Return Scope Org");
        Dealer dealer = fixtures.dealer(org.getId(), "RS Dealer");
        Farmer farmer = fixtures.farmer(org.getId(), dealer.getId(), "RS Farmer");
        User admin = fixtures.user(org.getId(), "RS Admin", "ORGANIZATION_ADMIN");
        String token = loginToken(admin.getUsername(), fixtures.password());
        ProductCategory category = fixtures.category(org.getId(), "Feed", "FEED");
        Product product = fixtures.product(org.getId(), category.getId(), "RS Feed", "RS-FEED");

        long returnId = createReturn(token, farmer.getId(), product.getId(), "10.00", "100.00");

        User farmerUser = fixtures.farmerUser(org.getId(), farmer.getId(), "RS Farmer User");
        String farmerToken = loginToken(farmerUser.getUsername(), fixtures.password());
        getAuthed(farmerToken, "/api/v1/returns")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(1));
        getAuthed(farmerToken, "/api/v1/returns/" + returnId)
                .andExpect(status().isOk());

        performAuthed(post("/api/v1/returns/" + returnId + "/approve"), farmerToken)
                .andExpect(status().isForbidden());
        performAuthed(post("/api/v1/returns/" + returnId + "/complete"), farmerToken)
                .andExpect(status().isForbidden());
    }

    @Test
    void returnsAreTenantIsolated() throws Exception {
        Organization orgA = fixtures.organization("Return Tenant A");
        Organization orgB = fixtures.organization("Return Tenant B");
        Dealer dealerA = fixtures.dealer(orgA.getId(), "RTA Dealer");
        Farmer farmerA = fixtures.farmer(orgA.getId(), dealerA.getId(), "RTA Farmer");
        User adminA = fixtures.user(orgA.getId(), "RTA Admin", "ORGANIZATION_ADMIN");
        User adminB = fixtures.user(orgB.getId(), "RTB Admin", "ORGANIZATION_ADMIN");
        String tokenA = loginToken(adminA.getUsername(), fixtures.password());
        String tokenB = loginToken(adminB.getUsername(), fixtures.password());
        ProductCategory categoryA = fixtures.category(orgA.getId(), "Feed", "FEED");
        Product productA = fixtures.product(orgA.getId(), categoryA.getId(), "RTA Feed", "RTA-FEED");

        long returnId = createReturn(tokenA, farmerA.getId(), productA.getId(), "10.00", "100.00");

        getAuthed(tokenB, "/api/v1/returns/" + returnId)
                .andExpect(status().isNotFound());
        getAuthed(tokenB, "/api/v1/returns")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(0));
    }
}
