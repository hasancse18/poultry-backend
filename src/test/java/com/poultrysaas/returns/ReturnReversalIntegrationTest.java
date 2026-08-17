package com.poultrysaas.returns;

import static org.assertj.core.api.Assertions.assertThat;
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
import com.poultrysaas.reversal.repository.TransactionReversalRepository;
import com.poultrysaas.returns.entity.ReturnRequest;
import com.poultrysaas.returns.repository.ReturnRequestRepository;
import com.poultrysaas.user.entity.User;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;

class ReturnReversalIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private ReturnRequestRepository returnRequestRepository;

    @Autowired
    private InventoryRepository inventoryRepository;

    @Autowired
    private InventoryTransactionRepository transactionRepository;

    @Autowired
    private LedgerEntryRepository ledgerEntryRepository;

    @Autowired
    private TransactionReversalRepository reversalRepository;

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

    private long completeReturn(String token, long returnId) throws Exception {
        performAuthed(post("/api/v1/returns/" + returnId + "/approve"), token)
                .andExpect(status().isOk());
        String response = performAuthed(post("/api/v1/returns/" + returnId + "/complete"), token)
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).path("data").path("id").asLong();
    }

    private void reverse(String token, long returnId) throws Exception {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("reason", "Recorded in error");
        performAuthed(post("/api/v1/returns/" + returnId + "/reverse")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)), token);
    }

    @Test
    void reverseRestoresInventoryAndFarmerOutstanding() throws Exception {
        Organization org = fixtures.organization("RetRev Org");
        Dealer dealer = fixtures.dealer(org.getId(), "RR Dealer");
        Farmer farmer = fixtures.farmer(org.getId(), dealer.getId(), "RR Farmer");
        User admin = fixtures.user(org.getId(), "RR Admin", "ORGANIZATION_ADMIN");
        String token = loginToken(admin.getUsername(), fixtures.password());
        ProductCategory category = fixtures.category(org.getId(), "Feed", "FEED");
        Product product = fixtures.product(org.getId(), category.getId(), "RR Feed", "RR-FEED");

        long returnId = createReturn(token, farmer.getId(), product.getId(), "50.00", "100.00");
        long completedId = completeReturn(token, returnId);

        assertThat(inventoryRepository.findDealerByOrganizationIdAndProductIdAndDealerId(
                org.getId(), product.getId(), dealer.getId()).orElseThrow().getQuantity())
                .isEqualByComparingTo("50.00");
        getAuthed(token, "/api/v1/farmers/" + farmer.getId() + "/outstanding")
                .andExpect(jsonPath("$.data.outstandingAmount").value(-5000.00));

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("reason", "Recorded in error");
        String reverseResponse = performAuthed(post("/api/v1/returns/" + returnId + "/reverse")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)), token)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("REVERSED"))
                .andExpect(jsonPath("$.data.reversalOfId").value(returnId))
                .andExpect(jsonPath("$.data.reversalReason").value("Recorded in error"))
                .andExpect(jsonPath("$.data.reversedBy").value(admin.getUsername()))
                .andReturn().getResponse().getContentAsString();
        long reversalId = objectMapper.readTree(reverseResponse).path("data").path("id").asLong();

        assertThat(inventoryRepository.findDealerByOrganizationIdAndProductIdAndDealerId(
                org.getId(), product.getId(), dealer.getId()).orElseThrow().getQuantity())
                .isEqualByComparingTo("0");
        getAuthed(token, "/api/v1/farmers/" + farmer.getId() + "/outstanding")
                .andExpect(jsonPath("$.data.outstandingAmount").value(0.0));

        getAuthed(token, "/api/v1/returns/" + returnId)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("REVERSED"))
                .andExpect(jsonPath("$.data.reversedBy").value(admin.getUsername()));

        List<InventoryTransaction> txns = transactionRepository.findAll().stream()
                .filter(t -> t.getOrganizationId().equals(org.getId()))
                .toList();
        assertThat(txns).hasSize(2);
        InventoryTransaction reversalTxn = txns.stream()
                .filter(t -> t.getType() == InventoryTransactionType.REVERSAL)
                .findFirst().orElseThrow();
        assertThat(reversalTxn.getReferenceType()).isEqualTo("RETURN");
        assertThat(reversalTxn.getReferenceId()).isEqualTo(reversalId);

        List<LedgerEntry> entries = ledgerEntryRepository.findAll().stream()
                .filter(e -> e.getOrganizationId().equals(org.getId()))
                .toList();
        assertThat(entries).hasSize(2);
        assertThat(entries).anyMatch(e -> e.getEntryType() == LedgerEntryType.CREDIT
                && e.getReturnRequestId().equals(returnId));
        assertThat(entries).anyMatch(e -> e.getEntryType() == LedgerEntryType.DEBIT
                && e.getReturnRequestId().equals(reversalId));

        assertThat(reversalRepository.findAll()).anyMatch(r ->
                r.getReversalDocumentId().equals(reversalId));

        ReturnRequest original = returnRequestRepository.findByOrganizationIdAndId(
                org.getId(), returnId).orElseThrow();
        assertThat(original.getReversedAt()).isNotNull();
        assertThat(original.getReversalReason()).isEqualTo("Recorded in error");
        assertThat(completedId).isEqualTo(returnId);
    }

    @Test
    void doubleReversalOfReturnIsRejected() throws Exception {
        Organization org = fixtures.organization("DblRetRev Org");
        Dealer dealer = fixtures.dealer(org.getId(), "DRR Dealer");
        Farmer farmer = fixtures.farmer(org.getId(), dealer.getId(), "DRR Farmer");
        User admin = fixtures.user(org.getId(), "DRR Admin", "ORGANIZATION_ADMIN");
        String token = loginToken(admin.getUsername(), fixtures.password());
        ProductCategory category = fixtures.category(org.getId(), "Feed", "FEED");
        Product product = fixtures.product(org.getId(), category.getId(), "DRR Feed", "DRR-FEED");

        long returnId = createReturn(token, farmer.getId(), product.getId(), "50.00", "100.00");
        completeReturn(token, returnId);
        reverse(token, returnId);
        assertThat(reversalRepository.findAll()).hasSize(1);

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("reason", "again");
        performAuthed(post("/api/v1/returns/" + returnId + "/reverse")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)), token)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BUSINESS_ERROR"));

        assertThat(reversalRepository.findAll()).hasSize(1);
        assertThat(inventoryRepository.findDealerByOrganizationIdAndProductIdAndDealerId(
                org.getId(), product.getId(), dealer.getId()).orElseThrow().getQuantity())
                .isEqualByComparingTo("0");
    }

    @Test
    void onlyCompletedReturnCanBeReversed() throws Exception {
        Organization org = fixtures.organization("PendingRev Org");
        Dealer dealer = fixtures.dealer(org.getId(), "PR Dealer");
        Farmer farmer = fixtures.farmer(org.getId(), dealer.getId(), "PR Farmer");
        User admin = fixtures.user(org.getId(), "PR Admin", "ORGANIZATION_ADMIN");
        String token = loginToken(admin.getUsername(), fixtures.password());
        ProductCategory category = fixtures.category(org.getId(), "Feed", "FEED");
        Product product = fixtures.product(org.getId(), category.getId(), "PR Feed", "PR-FEED");

        long returnId = createReturn(token, farmer.getId(), product.getId(), "50.00", "100.00");

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("reason", "nope");
        performAuthed(post("/api/v1/returns/" + returnId + "/reverse")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)), token)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BUSINESS_ERROR"));
        assertThat(reversalRepository.findAll()).isEmpty();
    }

    @Test
    void consumedReturnStockCannotBeReversed() throws Exception {
        Organization org = fixtures.organization("ConsumedRev Org");
        Dealer dealer = fixtures.dealer(org.getId(), "CR Dealer");
        Farmer farmer = fixtures.farmer(org.getId(), dealer.getId(), "CR Farmer");
        User admin = fixtures.user(org.getId(), "CR Admin", "ORGANIZATION_ADMIN");
        String token = loginToken(admin.getUsername(), fixtures.password());
        ProductCategory category = fixtures.category(org.getId(), "Feed", "FEED");
        Product product = fixtures.product(org.getId(), category.getId(), "CR Feed", "CR-FEED");

        long returnId = createReturn(token, farmer.getId(), product.getId(), "50.00", "100.00");
        completeReturn(token, returnId);

        Map<String, Object> adjust = new LinkedHashMap<>();
        adjust.put("productId", product.getId());
        adjust.put("quantity", "-50.00");
        adjust.put("stockPoint", "DEALER");
        adjust.put("dealerId", dealer.getId());
        adjust.put("reason", "Consumed for test");
        performAuthed(post("/api/v1/inventory/adjustment")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(adjust)), token)
                .andExpect(status().isOk());

        assertThat(inventoryRepository.findDealerByOrganizationIdAndProductIdAndDealerId(
                org.getId(), product.getId(), dealer.getId()).orElseThrow().getQuantity())
                .isEqualByComparingTo("0");

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("reason", "late");
        performAuthed(post("/api/v1/returns/" + returnId + "/reverse")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)), token)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INSUFFICIENT_STOCK"));
        assertThat(reversalRepository.findAll()).isEmpty();
    }

    @Test
    void crossTenantReturnReversalIsRejected() throws Exception {
        Organization orgA = fixtures.organization("RetRevA Org");
        Organization orgB = fixtures.organization("RetRevB Org");
        Dealer dealerA = fixtures.dealer(orgA.getId(), "RRA Dealer");
        Farmer farmerA = fixtures.farmer(orgA.getId(), dealerA.getId(), "RRA Farmer");
        User adminA = fixtures.user(orgA.getId(), "RRA Admin", "ORGANIZATION_ADMIN");
        User adminB = fixtures.user(orgB.getId(), "RRB Admin", "ORGANIZATION_ADMIN");
        String tokenA = loginToken(adminA.getUsername(), fixtures.password());
        String tokenB = loginToken(adminB.getUsername(), fixtures.password());
        ProductCategory category = fixtures.category(orgA.getId(), "Feed", "FEED");
        Product product = fixtures.product(orgA.getId(), category.getId(), "RRA Feed", "RRA-FEED");

        long returnId = createReturn(tokenA, farmerA.getId(), product.getId(), "50.00", "100.00");
        completeReturn(tokenA, returnId);

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("reason", "cross tenant");
        performAuthed(post("/api/v1/returns/" + returnId + "/reverse")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)), tokenB)
                .andExpect(status().isNotFound());
        assertThat(reversalRepository.findAll()).isEmpty();
    }
}
