package com.poultrysaas.common;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.poultrysaas.dealer.entity.Dealer;
import com.poultrysaas.farmer.entity.Farmer;
import com.poultrysaas.ledger.entity.LedgerEntry;
import com.poultrysaas.ledger.entity.LedgerEntryType;
import com.poultrysaas.ledger.repository.LedgerEntryRepository;
import com.poultrysaas.organization.entity.Organization;
import com.poultrysaas.product.entity.Product;
import com.poultrysaas.productcategory.entity.ProductCategory;
import com.poultrysaas.user.entity.User;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;

class FinancialConsistencyIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private LedgerEntryRepository ledgerEntryRepository;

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

    private BigDecimal sumEntriesForFarmer(long farmerId) {
        return ledgerEntryRepository.findAll().stream()
                .filter(e -> e.getFarmerId() != null && e.getFarmerId().equals(farmerId))
                .map(e -> e.getEntryType() == LedgerEntryType.DEBIT
                        ? e.getAmount()
                        : e.getAmount().negate())
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    @Test
    void outstandingMatchesComputedLedgerBalance() throws Exception {
        Organization org = fixtures.organization("Fin Org");
        Dealer dealer = fixtures.dealer(org.getId(), "Fin Dealer");
        Farmer farmer = fixtures.farmer(org.getId(), dealer.getId(), "Fin Farmer");
        ProductCategory category = fixtures.category(org.getId(), "Fin Cat", "VCH-FN");
        Product product = fixtures.product(org.getId(), category.getId(), "Fin Feed", "VCH-FG");
        User admin = fixtures.user(org.getId(), "Fin Admin", "ORGANIZATION_ADMIN");
        String token = loginToken(admin.getUsername(), fixtures.password());

        Map<String, Object> purchase = new LinkedHashMap<>();
        purchase.put("productId", product.getId());
        purchase.put("quantity", "100.00");
        purchase.put("stockPoint", "DEALER");
        purchase.put("dealerId", dealer.getId());
        performAuthed(post("/api/v1/inventory/purchase")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(purchase)), token)
                .andExpect(status().isOk());

        long voucherId = createVoucher(token, dealer.getId(), farmer.getId(), product.getId(), "10.00", "50.00");
        performAuthed(post("/api/v1/vouchers/" + voucherId + "/confirm"), token).andExpect(status().isOk());
        performAuthed(post("/api/v1/vouchers/" + voucherId + "/post"), token).andExpect(status().isOk());

        BigDecimal balance = sumEntriesForFarmer(farmer.getId());
        getAuthed(token, "/api/v1/farmers/" + farmer.getId() + "/outstanding")
                .andExpect(jsonPath("$.data.outstandingAmount").value(balance.doubleValue()));

        Map<String, Object> reverseBody = new LinkedHashMap<>();
        reverseBody.put("reason", "reversal consistency");
        performAuthed(post("/api/v1/vouchers/" + voucherId + "/reverse")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(reverseBody)), token)
                .andExpect(status().isOk());

        BigDecimal afterReversal = sumEntriesForFarmer(farmer.getId());
        assertThat(afterReversal).isEqualByComparingTo("0");
        getAuthed(token, "/api/v1/farmers/" + farmer.getId() + "/outstanding")
                .andExpect(jsonPath("$.data.outstandingAmount").value(0.0));
    }

    @Test
    void everyPostingHasExactlyOneLedgerEntry() throws Exception {
        Organization org = fixtures.organization("OneLedger Org");
        Dealer dealer = fixtures.dealer(org.getId(), "OL Dealer");
        Farmer farmer = fixtures.farmer(org.getId(), dealer.getId(), "OL Farmer");
        ProductCategory category = fixtures.category(org.getId(), "OL Cat", "VCH-OL");
        Product product = fixtures.product(org.getId(), category.getId(), "OL Feed", "VCH-OF");
        User admin = fixtures.user(org.getId(), "OL Admin", "ORGANIZATION_ADMIN");
        String token = loginToken(admin.getUsername(), fixtures.password());

        Map<String, Object> purchase = new LinkedHashMap<>();
        purchase.put("productId", product.getId());
        purchase.put("quantity", "100.00");
        purchase.put("stockPoint", "DEALER");
        purchase.put("dealerId", dealer.getId());
        performAuthed(post("/api/v1/inventory/purchase")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(purchase)), token)
                .andExpect(status().isOk());

        long voucherId = createVoucher(token, dealer.getId(), farmer.getId(), product.getId(), "4.00", "25.00");
        performAuthed(post("/api/v1/vouchers/" + voucherId + "/confirm"), token).andExpect(status().isOk());
        performAuthed(post("/api/v1/vouchers/" + voucherId + "/post"), token).andExpect(status().isOk());

        List<LedgerEntry> entries = ledgerEntryRepository.findAll();
        long voucherLedgerCount = entries.stream()
                .filter(e -> e.getVoucherId() != null && e.getVoucherId().equals(voucherId))
                .count();
        assertThat(voucherLedgerCount).isEqualTo(1);
        assertThat(entries.stream().filter(e -> e.getFarmerId().equals(farmer.getId()))).hasSize(1);

        Map<String, Object> reverseBody = new LinkedHashMap<>();
        reverseBody.put("reason", "exactly once");
        performAuthed(post("/api/v1/vouchers/" + voucherId + "/reverse")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(reverseBody)), token)
                .andExpect(status().isOk());

        List<LedgerEntry> afterReversal = ledgerEntryRepository.findAll();
        long originalLedger = afterReversal.stream()
                .filter(e -> e.getVoucherId() != null && e.getVoucherId().equals(voucherId))
                .count();
        long reversalLedger = afterReversal.stream()
                .filter(e -> e.getVoucherId() != null && !e.getVoucherId().equals(voucherId))
                .count();
        assertThat(originalLedger).isEqualTo(1);
        assertThat(reversalLedger).isEqualTo(1);
        assertThat(afterReversal.stream().filter(e -> e.getFarmerId().equals(farmer.getId()))).hasSize(2);
    }
}
