package com.poultrysaas.voucher;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.poultrysaas.common.AbstractIntegrationTest;
import com.poultrysaas.dealer.entity.Dealer;
import com.poultrysaas.farmer.entity.Farmer;
import com.poultrysaas.inventory.entity.Inventory;
import com.poultrysaas.inventory.repository.InventoryRepository;
import com.poultrysaas.ledger.repository.LedgerEntryRepository;
import com.poultrysaas.organization.entity.Organization;
import com.poultrysaas.product.entity.Product;
import com.poultrysaas.productcategory.entity.ProductCategory;
import com.poultrysaas.user.entity.User;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;

class VoucherFlowIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private InventoryRepository inventoryRepository;

    @Autowired
    private LedgerEntryRepository ledgerEntryRepository;

    private void purchase(String token, long productId, String quantity, long dealerId) throws Exception {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("productId", productId);
        body.put("quantity", quantity);
        body.put("stockPoint", "DEALER");
        body.put("dealerId", dealerId);
        performAuthed(post("/api/v1/inventory/purchase")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)), token)
                .andExpect(status().isOk());
    }

    private long createVoucher(String token, long dealerId, long farmerId, long productId,
                               String quantity, String unitPrice) throws Exception {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("productId", productId);
        item.put("quantity", quantity);
        item.put("unitPrice", unitPrice);
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("dealerId", dealerId);
        body.put("farmerId", farmerId);
        body.put("voucherDate", LocalDate.now().toString());
        body.put("discount", "0");
        body.put("items", List.of(item));
        String response = performAuthed(post("/api/v1/vouchers")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)), token)
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).path("data").path("id").asLong();
    }

    private void confirmVoucher(String token, long voucherId) throws Exception {
        performAuthed(post("/api/v1/vouchers/" + voucherId + "/confirm"), token)
                .andExpect(status().isOk());
    }

    private void postVoucher(String token, long voucherId) throws Exception {
        performAuthed(post("/api/v1/vouchers/" + voucherId + "/post"), token)
                .andExpect(status().isOk());
    }

    @Test
    void postReducesDealerStockAndCreatesLedgerDebit() throws Exception {
        Organization org = fixtures.organization("Voucher Flow Org");
        Dealer dealer = fixtures.dealer(org.getId(), "Voucher Dealer");
        Farmer farmer = fixtures.farmer(org.getId(), dealer.getId(), "Voucher Farmer");
        ProductCategory category = fixtures.category(org.getId(), "Feed Cat", "VCH-FEED");
        Product product = fixtures.product(org.getId(), category.getId(), "Voucher Feed", "VCH-FD");
        User admin = fixtures.user(org.getId(), "Voucher Admin", "ORGANIZATION_ADMIN");
        String token = loginToken(admin.getUsername(), fixtures.password());

        purchase(token, product.getId(), "100.00", dealer.getId());
        long voucherId = createVoucher(token, dealer.getId(), farmer.getId(), product.getId(), "40.00", "150.00");
        confirmVoucher(token, voucherId);
        postVoucher(token, voucherId);

        Inventory inventory = inventoryRepository.findAll().stream()
                .filter(i -> i.getProductId().equals(product.getId())
                        && i.getDealerId() != null && i.getDealerId().equals(dealer.getId()))
                .findFirst().orElseThrow();
        assertThat(inventory.getQuantity()).isEqualByComparingTo("60.00");

        getAuthed(token, "/api/v1/farmers/" + farmer.getId() + "/outstanding")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.outstandingAmount").value(6000.00));
        getAuthed(token, "/api/v1/farmers/" + farmer.getId() + "/ledger")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(1))
                .andExpect(jsonPath("$.data.content[0].entryType").value("DEBIT"))
                .andExpect(jsonPath("$.data.content[0].amount").value(6000.00));
    }

    @Test
    void duplicatePostIsRejectedAndStockNotDoubleDeducted() throws Exception {
        Organization org = fixtures.organization("Duplicate Post Org");
        Dealer dealer = fixtures.dealer(org.getId(), "Dup Dealer");
        Farmer farmer = fixtures.farmer(org.getId(), dealer.getId(), "Dup Farmer");
        ProductCategory category = fixtures.category(org.getId(), "Med Cat", "VCH-MED");
        Product product = fixtures.product(org.getId(), category.getId(), "Dup Med", "VCH-MD");
        User admin = fixtures.user(org.getId(), "Dup Admin", "ORGANIZATION_ADMIN");
        String token = loginToken(admin.getUsername(), fixtures.password());

        purchase(token, product.getId(), "50.00", dealer.getId());
        long voucherId = createVoucher(token, dealer.getId(), farmer.getId(), product.getId(), "10.00", "20.00");
        confirmVoucher(token, voucherId);
        postVoucher(token, voucherId);
        performAuthed(post("/api/v1/vouchers/" + voucherId + "/post"), token)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_VOUCHER"));

        Inventory inventory = inventoryRepository.findAll().stream()
                .filter(i -> i.getProductId().equals(product.getId())
                        && i.getDealerId() != null && i.getDealerId().equals(dealer.getId()))
                .findFirst().orElseThrow();
        assertThat(inventory.getQuantity()).isEqualByComparingTo("40.00");
        assertThat(ledgerEntryRepository.findAll()).hasSize(1);
    }

    @Test
    void insufficientDealerStockPreventsPostAndRollsBack() throws Exception {
        Organization org = fixtures.organization("Insufficient Org");
        Dealer dealer = fixtures.dealer(org.getId(), "Short Dealer");
        Farmer farmer = fixtures.farmer(org.getId(), dealer.getId(), "Short Farmer");
        ProductCategory category = fixtures.category(org.getId(), "Vacc Cat", "VCH-VAC");
        Product product = fixtures.product(org.getId(), category.getId(), "Short Vaccine", "VCH-VC");
        User admin = fixtures.user(org.getId(), "Short Admin", "ORGANIZATION_ADMIN");
        String token = loginToken(admin.getUsername(), fixtures.password());

        purchase(token, product.getId(), "5.00", dealer.getId());
        long voucherId = createVoucher(token, dealer.getId(), farmer.getId(), product.getId(), "10.00", "30.00");
        confirmVoucher(token, voucherId);
        performAuthed(post("/api/v1/vouchers/" + voucherId + "/post"), token)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INSUFFICIENT_STOCK"));

        Inventory inventory = inventoryRepository.findAll().stream()
                .filter(i -> i.getProductId().equals(product.getId())
                        && i.getDealerId() != null && i.getDealerId().equals(dealer.getId()))
                .findFirst().orElseThrow();
        assertThat(inventory.getQuantity()).isEqualByComparingTo("5.00");
        assertThat(ledgerEntryRepository.findAll()).isEmpty();
        getAuthed(token, "/api/v1/vouchers/" + voucherId)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("CONFIRMED"));
    }

    @Test
    void farmerCannotBelongToDifferentDealer() throws Exception {
        Organization org = fixtures.organization("Mismatch Org");
        Dealer dealerA = fixtures.dealer(org.getId(), "Dealer A");
        Dealer dealerB = fixtures.dealer(org.getId(), "Dealer B");
        Farmer farmer = fixtures.farmer(org.getId(), dealerB.getId(), "Farmer B");
        ProductCategory category = fixtures.category(org.getId(), "Feed Cat", "VCH-FED");
        Product product = fixtures.product(org.getId(), category.getId(), "Feed", "VCH-FD2");
        User admin = fixtures.user(org.getId(), "Mismatch Admin", "ORGANIZATION_ADMIN");
        String token = loginToken(admin.getUsername(), fixtures.password());

        Map<String, Object> item = new LinkedHashMap<>();
        item.put("productId", product.getId());
        item.put("quantity", "5.00");
        item.put("unitPrice", "10.00");
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("dealerId", dealerA.getId());
        body.put("farmerId", farmer.getId());
        body.put("voucherDate", LocalDate.now().toString());
        body.put("discount", "0");
        body.put("items", List.of(item));
        performAuthed(post("/api/v1/vouchers")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)), token)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BUSINESS_ERROR"));
    }

    @Test
    void dealerUserOnlyManagesOwnVouchers() throws Exception {
        Organization org = fixtures.organization("Dealer Scope Org");
        Dealer own = fixtures.dealer(org.getId(), "Own Dealer");
        Dealer other = fixtures.dealer(org.getId(), "Other Dealer");
        Farmer ownFarmer = fixtures.farmer(org.getId(), own.getId(), "Own Farmer");
        Farmer otherFarmer = fixtures.farmer(org.getId(), other.getId(), "Other Farmer");
        ProductCategory category = fixtures.category(org.getId(), "Feed Cat", "VCH-FEED");
        Product product = fixtures.product(org.getId(), category.getId(), "Feed", "VCH-FE");
        User admin = fixtures.user(org.getId(), "Scope Admin", "ORGANIZATION_ADMIN");
        String adminToken = loginToken(admin.getUsername(), fixtures.password());
        User dealerUser = fixtures.dealerUser(org.getId(), own.getId(), "Scope Dealer User");
        String dealerToken = loginToken(dealerUser.getUsername(), fixtures.password());

        purchase(adminToken, product.getId(), "20.00", own.getId());
        long voucherId = createVoucher(adminToken, other.getId(), otherFarmer.getId(), product.getId(), "3.00", "5.00");

        performAuthed(post("/api/v1/vouchers/" + voucherId + "/confirm"), dealerToken)
                .andExpect(status().isForbidden());
        getAuthed(dealerToken, "/api/v1/vouchers")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(0));
    }

    @Test
    void postedVoucherCannotBeCancelled() throws Exception {
        Organization org = fixtures.organization("No Cancel Org");
        Dealer dealer = fixtures.dealer(org.getId(), "NC Dealer");
        Farmer farmer = fixtures.farmer(org.getId(), dealer.getId(), "NC Farmer");
        ProductCategory category = fixtures.category(org.getId(), "Feed Cat", "VCH-FC");
        Product product = fixtures.product(org.getId(), category.getId(), "NC Feed", "VCH-NC");
        User admin = fixtures.user(org.getId(), "NC Admin", "ORGANIZATION_ADMIN");
        String token = loginToken(admin.getUsername(), fixtures.password());

        purchase(token, product.getId(), "10.00", dealer.getId());
        long voucherId = createVoucher(token, dealer.getId(), farmer.getId(), product.getId(), "2.00", "4.00");
        confirmVoucher(token, voucherId);
        postVoucher(token, voucherId);
        performAuthed(post("/api/v1/vouchers/" + voucherId + "/cancel"), token)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_VOUCHER"));
    }

    @Test
    void crossTenantFarmerIdCannotCreateVoucherOrReadData() throws Exception {
        Organization orgA = fixtures.organization("Cross A Org");
        Organization orgB = fixtures.organization("Cross B Org");
        Dealer dealerB = fixtures.dealer(orgB.getId(), "B Dealer");
        Farmer farmerB = fixtures.farmer(orgB.getId(), dealerB.getId(), "B Farmer");
        ProductCategory categoryA = fixtures.category(orgA.getId(), "Feed Cat", "VCH-CA");
        Product productA = fixtures.product(orgA.getId(), categoryA.getId(), "A Feed", "VCH-AF");
        User adminA = fixtures.user(orgA.getId(), "A Admin", "ORGANIZATION_ADMIN");
        String tokenA = loginToken(adminA.getUsername(), fixtures.password());

        Map<String, Object> item = new LinkedHashMap<>();
        item.put("productId", productA.getId());
        item.put("quantity", "1.00");
        item.put("unitPrice", "1.00");
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("dealerId", dealerB.getId());
        body.put("farmerId", farmerB.getId());
        body.put("voucherDate", LocalDate.now().toString());
        body.put("discount", "0");
        body.put("items", List.of(item));
        performAuthed(post("/api/v1/vouchers")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)), tokenA)
                .andExpect(status().isBadRequest());
        getAuthed(tokenA, "/api/v1/farmers/" + farmerB.getId() + "/outstanding")
                .andExpect(status().isNotFound());
    }
}
