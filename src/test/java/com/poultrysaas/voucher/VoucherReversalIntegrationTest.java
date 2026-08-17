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
import com.poultrysaas.inventory.entity.InventoryTransactionType;
import com.poultrysaas.inventory.repository.InventoryRepository;
import com.poultrysaas.inventory.repository.InventoryTransactionRepository;
import com.poultrysaas.ledger.repository.LedgerEntryRepository;
import com.poultrysaas.organization.entity.Organization;
import com.poultrysaas.product.entity.Product;
import com.poultrysaas.productcategory.entity.ProductCategory;
import com.poultrysaas.reversal.repository.TransactionReversalRepository;
import com.poultrysaas.user.entity.User;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;

class VoucherReversalIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private InventoryRepository inventoryRepository;

    @Autowired
    private InventoryTransactionRepository inventoryTransactionRepository;

    @Autowired
    private LedgerEntryRepository ledgerEntryRepository;

    @Autowired
    private TransactionReversalRepository reversalRepository;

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

    private Inventory dealerInventory(Organization org, Dealer dealer, Product product) {
        return inventoryRepository.findAll().stream()
                .filter(i -> i.getOrganizationId().equals(org.getId())
                        && i.getProductId().equals(product.getId())
                        && i.getDealerId() != null && i.getDealerId().equals(dealer.getId()))
                .findFirst().orElseThrow();
    }

    @Test
    void reverseRestoresStockAndOutstandingAndAddsCreditLedger() throws Exception {
        Organization org = fixtures.organization("Rev Org");
        Dealer dealer = fixtures.dealer(org.getId(), "Rev Dealer");
        Farmer farmer = fixtures.farmer(org.getId(), dealer.getId(), "Rev Farmer");
        ProductCategory category = fixtures.category(org.getId(), "Rev Cat", "VCH-REV");
        Product product = fixtures.product(org.getId(), category.getId(), "Rev Feed", "VCH-RV");
        User admin = fixtures.user(org.getId(), "Rev Admin", "ORGANIZATION_ADMIN");
        String token = loginToken(admin.getUsername(), fixtures.password());

        purchase(token, product.getId(), "100.00", dealer.getId());
        long voucherId = createVoucher(token, dealer.getId(), farmer.getId(), product.getId(), "40.00", "150.00");
        confirmVoucher(token, voucherId);
        postVoucher(token, voucherId);

        assertThat(dealerInventory(org, dealer, product).getQuantity()).isEqualByComparingTo("60.00");
        getAuthed(token, "/api/v1/farmers/" + farmer.getId() + "/outstanding")
                .andExpect(jsonPath("$.data.outstandingAmount").value(6000.00));

        Map<String, Object> reverseBody = new LinkedHashMap<>();
        reverseBody.put("reason", "Wrong entry recorded");
        String reverseResponse = performAuthed(post("/api/v1/vouchers/" + voucherId + "/reverse")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(reverseBody)), token)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.reversalOfId").value(voucherId))
                .andExpect(jsonPath("$.data.status").value("POSTED"))
                .andReturn().getResponse().getContentAsString();
        long reversalId = objectMapper.readTree(reverseResponse).path("data").path("id").asLong();

        getAuthed(token, "/api/v1/vouchers/" + voucherId)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("REVERSED"))
                .andExpect(jsonPath("$.data.reversalReason").value("Wrong entry recorded"));

        assertThat(dealerInventory(org, dealer, product).getQuantity()).isEqualByComparingTo("100.00");
        getAuthed(token, "/api/v1/farmers/" + farmer.getId() + "/outstanding")
                .andExpect(jsonPath("$.data.outstandingAmount").value(0.0));

        getAuthed(token, "/api/v1/farmers/" + farmer.getId() + "/ledger")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(2))
                .andExpect(jsonPath("$.data.content[?(@.entryType == 'DEBIT')].amount").value(6000.00))
                .andExpect(jsonPath("$.data.content[?(@.entryType == 'CREDIT')].amount").value(6000.00))
                .andExpect(jsonPath("$.data.content[?(@.entryType == 'CREDIT')].voucherId").value((int) reversalId));

        assertThat(reversalRepository.findAll()).anyMatch(r ->
                r.getReversalDocumentId().equals(reversalId));
    }

    @Test
    void reverseRecordsReversalInventoryTransactionType() throws Exception {
        Organization org = fixtures.organization("Rev Tx Org");
        Dealer dealer = fixtures.dealer(org.getId(), "RT Dealer");
        Farmer farmer = fixtures.farmer(org.getId(), dealer.getId(), "RT Farmer");
        ProductCategory category = fixtures.category(org.getId(), "Tx Cat", "VCH-TX");
        Product product = fixtures.product(org.getId(), category.getId(), "Tx Feed", "VCH-TF");
        User admin = fixtures.user(org.getId(), "Tx Admin", "ORGANIZATION_ADMIN");
        String token = loginToken(admin.getUsername(), fixtures.password());

        purchase(token, product.getId(), "50.00", dealer.getId());
        long voucherId = createVoucher(token, dealer.getId(), farmer.getId(), product.getId(), "10.00", "5.00");
        confirmVoucher(token, voucherId);
        postVoucher(token, voucherId);

        Map<String, Object> reverseBody = new LinkedHashMap<>();
        reverseBody.put("reason", "test");
        performAuthed(post("/api/v1/vouchers/" + voucherId + "/reverse")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(reverseBody)), token)
                .andExpect(status().isOk());

        assertThat(inventoryTransactionRepository.findAll())
                .anyMatch(t -> t.getType() == InventoryTransactionType.REVERSAL);
    }

    @Test
    void doubleReversalIsRejected() throws Exception {
        Organization org = fixtures.organization("Dbl Rev Org");
        Dealer dealer = fixtures.dealer(org.getId(), "DR Dealer");
        Farmer farmer = fixtures.farmer(org.getId(), dealer.getId(), "DR Farmer");
        ProductCategory category = fixtures.category(org.getId(), "Dbl Cat", "VCH-DR");
        Product product = fixtures.product(org.getId(), category.getId(), "Dbl Feed", "VCH-DB");
        User admin = fixtures.user(org.getId(), "Dbl Admin", "ORGANIZATION_ADMIN");
        String token = loginToken(admin.getUsername(), fixtures.password());

        purchase(token, product.getId(), "30.00", dealer.getId());
        long voucherId = createVoucher(token, dealer.getId(), farmer.getId(), product.getId(), "8.00", "9.00");
        confirmVoucher(token, voucherId);
        postVoucher(token, voucherId);

        Map<String, Object> reverseBody = new LinkedHashMap<>();
        reverseBody.put("reason", "first");
        performAuthed(post("/api/v1/vouchers/" + voucherId + "/reverse")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(reverseBody)), token)
                .andExpect(status().isOk());

        performAuthed(post("/api/v1/vouchers/" + voucherId + "/reverse")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(reverseBody)), token)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_VOUCHER"));

        assertThat(reversalRepository.findAll()).hasSize(1);
        assertThat(dealerInventory(org, dealer, product).getQuantity()).isEqualByComparingTo("30.00");
    }

    @Test
    void onlyPostedVoucherCanBeReversed() throws Exception {
        Organization org = fixtures.organization("No Rev Org");
        Dealer dealer = fixtures.dealer(org.getId(), "NR Dealer");
        Farmer farmer = fixtures.farmer(org.getId(), dealer.getId(), "NR Farmer");
        ProductCategory category = fixtures.category(org.getId(), "NR Cat", "VCH-NR");
        Product product = fixtures.product(org.getId(), category.getId(), "NR Feed", "VCH-NF");
        User admin = fixtures.user(org.getId(), "NR Admin", "ORGANIZATION_ADMIN");
        String token = loginToken(admin.getUsername(), fixtures.password());

        long voucherId = createVoucher(token, dealer.getId(), farmer.getId(), product.getId(), "2.00", "3.00");

        Map<String, Object> reverseBody = new LinkedHashMap<>();
        reverseBody.put("reason", "too early");
        performAuthed(post("/api/v1/vouchers/" + voucherId + "/reverse")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(reverseBody)), token)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_VOUCHER"));
        assertThat(reversalRepository.findAll()).isEmpty();
    }

    @Test
    void crossTenantReverseIsRejected() throws Exception {
        Organization orgA = fixtures.organization("RevA Org");
        Organization orgB = fixtures.organization("RevB Org");
        Dealer dealerA = fixtures.dealer(orgA.getId(), "RA Dealer");
        Farmer farmerA = fixtures.farmer(orgA.getId(), dealerA.getId(), "RA Farmer");
        ProductCategory categoryA = fixtures.category(orgA.getId(), "RA Cat", "VCH-RA");
        Product productA = fixtures.product(orgA.getId(), categoryA.getId(), "RA Feed", "VCH-RF");
        User adminA = fixtures.user(orgA.getId(), "RA Admin", "ORGANIZATION_ADMIN");
        User adminB = fixtures.user(orgB.getId(), "RB Admin", "ORGANIZATION_ADMIN");
        String tokenA = loginToken(adminA.getUsername(), fixtures.password());
        String tokenB = loginToken(adminB.getUsername(), fixtures.password());

        purchase(tokenA, productA.getId(), "20.00", dealerA.getId());
        long voucherId = createVoucher(tokenA, dealerA.getId(), farmerA.getId(), productA.getId(), "4.00", "2.00");
        confirmVoucher(tokenA, voucherId);
        postVoucher(tokenA, voucherId);

        Map<String, Object> reverseBody = new LinkedHashMap<>();
        reverseBody.put("reason", "cross tenant");
        performAuthed(post("/api/v1/vouchers/" + voucherId + "/reverse")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(reverseBody)), tokenB)
                .andExpect(status().isNotFound());
        assertThat(reversalRepository.findAll()).isEmpty();
    }

    @Test
    void reversedVoucherCannotBeReversedAgainOrCancelled() throws Exception {
        Organization org = fixtures.organization("RR Org");
        Dealer dealer = fixtures.dealer(org.getId(), "RR Dealer");
        Farmer farmer = fixtures.farmer(org.getId(), dealer.getId(), "RR Farmer");
        ProductCategory category = fixtures.category(org.getId(), "RR Cat", "VCH-RR");
        Product product = fixtures.product(org.getId(), category.getId(), "RR Feed", "VCH-RG");
        User admin = fixtures.user(org.getId(), "RR Admin", "ORGANIZATION_ADMIN");
        String token = loginToken(admin.getUsername(), fixtures.password());

        purchase(token, product.getId(), "15.00", dealer.getId());
        long voucherId = createVoucher(token, dealer.getId(), farmer.getId(), product.getId(), "5.00", "1.00");
        confirmVoucher(token, voucherId);
        postVoucher(token, voucherId);

        Map<String, Object> reverseBody = new LinkedHashMap<>();
        reverseBody.put("reason", "wrong");
        performAuthed(post("/api/v1/vouchers/" + voucherId + "/reverse")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(reverseBody)), token)
                .andExpect(status().isOk());

        performAuthed(post("/api/v1/vouchers/" + voucherId + "/cancel"), token)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_VOUCHER"));
    }
}
