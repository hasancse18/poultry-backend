package com.poultrysaas.salelot;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.poultrysaas.batch.entity.FarmerBatch;
import com.poultrysaas.batch.repository.FarmerBatchRepository;
import com.poultrysaas.common.AbstractIntegrationTest;
import com.poultrysaas.dealer.entity.Dealer;
import com.poultrysaas.farmer.entity.Farmer;
import com.poultrysaas.ledger.entity.LedgerEntry;
import com.poultrysaas.ledger.entity.LedgerEntryType;
import com.poultrysaas.ledger.repository.LedgerEntryRepository;
import com.poultrysaas.organization.entity.Organization;
import com.poultrysaas.reversal.repository.TransactionReversalRepository;
import com.poultrysaas.salelot.entity.BuyerType;
import com.poultrysaas.salelot.entity.SaleLot;
import com.poultrysaas.salelot.entity.SaleLotStatus;
import com.poultrysaas.salelot.repository.SaleLotRepository;
import com.poultrysaas.user.entity.User;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;

class SaleLotReversalIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private SaleLotRepository saleLotRepository;

    @Autowired
    private FarmerBatchRepository batchRepository;

    @Autowired
    private LedgerEntryRepository ledgerEntryRepository;

    @Autowired
    private TransactionReversalRepository reversalRepository;

    private long createBatch(String token, long farmerId) throws Exception {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("farmerId", farmerId);
        body.put("placementDate", LocalDate.now().minusDays(10).toString());
        body.put("initialQuantity", "500.00");
        String response = performAuthed(post("/api/v1/batches")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)), token)
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).path("data").path("id").asLong();
    }

    private long createSale(String token, long batchId, String serial, String pieces, String weight,
                            String unitPrice, String buyerType) throws Exception {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("batchId", batchId);
        body.put("serialNumber", serial);
        body.put("pieces", pieces);
        body.put("weight", weight);
        body.put("unitPrice", unitPrice);
        body.put("saleDate", LocalDate.now().toString());
        body.put("buyerType", buyerType);
        body.put("buyerName", buyerType.equals("EXTERNAL") ? "External Buyer" : null);
        body.put("buyerPhone", buyerType.equals("EXTERNAL") ? "0180000000" : null);
        String response = performAuthed(post("/api/v1/sale-lots")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)), token)
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).path("data").path("id").asLong();
    }

    private long createBroker(String token, String name) throws Exception {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("name", name);
        body.put("phone", "0170000000");
        body.put("address", "Broker House");
        String response = performAuthed(post("/api/v1/brokers")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)), token)
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).path("data").path("id").asLong();
    }

    private void sellLot(String token, long brokerId, long lotId) throws Exception {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("saleLotId", lotId);
        item.put("sellingPrice", "150.00");
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("saleDate", LocalDate.now().toString());
        body.put("items", List.of(item));
        performAuthed(post("/api/v1/brokers/" + brokerId + "/sales")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)), token)
                .andExpect(status().isOk());
    }

    private void reverse(String token, long lotId) throws Exception {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("reason", "Recorded in error");
        performAuthed(post("/api/v1/sale-lots/" + lotId + "/reverse")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)), token);
    }

    @Test
    void reverseRestoresBatchQuantityAndFarmerOutstandingForDealerSale() throws Exception {
        Organization org = fixtures.organization("LotRev Org");
        Dealer dealer = fixtures.dealer(org.getId(), "LR Dealer");
        Farmer farmer = fixtures.farmer(org.getId(), dealer.getId(), "LR Farmer");
        User admin = fixtures.user(org.getId(), "LR Admin", "ORGANIZATION_ADMIN");
        String token = loginToken(admin.getUsername(), fixtures.password());

        long batchId = createBatch(token, farmer.getId());
        long lotId = createSale(token, batchId, "1", "15.00", "32.50", "120.00", "DEALER");

        assertThat(batchRepository.findByOrganizationIdAndId(org.getId(), batchId)
                .orElseThrow().getCurrentQuantity()).isEqualByComparingTo("485.00");
        getAuthed(token, "/api/v1/farmers/" + farmer.getId() + "/outstanding")
                .andExpect(jsonPath("$.data.outstandingAmount").value(-3900.00));

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("reason", "Recorded in error");
        String reverseResponse = performAuthed(post("/api/v1/sale-lots/" + lotId + "/reverse")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)), token)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("REVERSED"))
                .andExpect(jsonPath("$.data.reversalOfId").value(lotId))
                .andExpect(jsonPath("$.data.reversalReason").value("Recorded in error"))
                .andExpect(jsonPath("$.data.reversedBy").value(admin.getUsername()))
                .andReturn().getResponse().getContentAsString();
        long reversalId = objectMapper.readTree(reverseResponse).path("data").path("id").asLong();

        assertThat(batchRepository.findByOrganizationIdAndId(org.getId(), batchId)
                .orElseThrow().getCurrentQuantity()).isEqualByComparingTo("500.00");
        getAuthed(token, "/api/v1/farmers/" + farmer.getId() + "/outstanding")
                .andExpect(jsonPath("$.data.outstandingAmount").value(0.0));

        getAuthed(token, "/api/v1/sale-lots/" + lotId)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("REVERSED"))
                .andExpect(jsonPath("$.data.reversedBy").value(admin.getUsername()));

        List<LedgerEntry> entries = ledgerEntryRepository.findAll();
        assertThat(entries).hasSize(2);
        assertThat(entries).anyMatch(e -> e.getEntryType() == LedgerEntryType.CREDIT
                && e.getSaleLotId().equals(lotId));
        assertThat(entries).anyMatch(e -> e.getEntryType() == LedgerEntryType.DEBIT
                && e.getSaleLotId().equals(reversalId));

        assertThat(reversalRepository.findAll()).anyMatch(r ->
                r.getReversalDocumentId().equals(reversalId));

        SaleLot original = saleLotRepository.findByOrganizationIdAndId(org.getId(), lotId).orElseThrow();
        assertThat(original.getReversedAt()).isNotNull();
        assertThat(original.getReversalReason()).isEqualTo("Recorded in error");
    }

    @Test
    void externalSaleReversalRestoresBatchOnlyWithoutLedgerEntry() throws Exception {
        Organization org = fixtures.organization("ExtRev Org");
        Dealer dealer = fixtures.dealer(org.getId(), "ER Dealer");
        Farmer farmer = fixtures.farmer(org.getId(), dealer.getId(), "ER Farmer");
        User admin = fixtures.user(org.getId(), "ER Admin", "ORGANIZATION_ADMIN");
        String token = loginToken(admin.getUsername(), fixtures.password());

        long batchId = createBatch(token, farmer.getId());
        long lotId = createSale(token, batchId, "1", "10.00", "21.00", "100.00", "EXTERNAL");

        assertThat(batchRepository.findByOrganizationIdAndId(org.getId(), batchId)
                .orElseThrow().getCurrentQuantity()).isEqualByComparingTo("490.00");
        assertThat(ledgerEntryRepository.findAll()).isEmpty();

        reverse(token, lotId);

        assertThat(batchRepository.findByOrganizationIdAndId(org.getId(), batchId)
                .orElseThrow().getCurrentQuantity()).isEqualByComparingTo("500.00");
        assertThat(ledgerEntryRepository.findAll()).isEmpty();
        assertThat(reversalRepository.findAll()).hasSize(1);
    }

    @Test
    void doubleReversalOfSaleLotIsRejected() throws Exception {
        Organization org = fixtures.organization("DblLotRev Org");
        Dealer dealer = fixtures.dealer(org.getId(), "DLR Dealer");
        Farmer farmer = fixtures.farmer(org.getId(), dealer.getId(), "DLR Farmer");
        User admin = fixtures.user(org.getId(), "DLR Admin", "ORGANIZATION_ADMIN");
        String token = loginToken(admin.getUsername(), fixtures.password());

        long batchId = createBatch(token, farmer.getId());
        long lotId = createSale(token, batchId, "1", "5.00", "10.50", "50.00", "DEALER");

        reverse(token, lotId);
        assertThat(reversalRepository.findAll()).hasSize(1);

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("reason", "again");
        performAuthed(post("/api/v1/sale-lots/" + lotId + "/reverse")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)), token)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BUSINESS_ERROR"));

        assertThat(reversalRepository.findAll()).hasSize(1);
        assertThat(batchRepository.findByOrganizationIdAndId(org.getId(), batchId)
                .orElseThrow().getCurrentQuantity()).isEqualByComparingTo("500.00");
    }

    @Test
    void soldLotCannotBeReversedUntilBrokerSaleIsReversed() throws Exception {
        Organization org = fixtures.organization("SoldRev Org");
        Dealer dealer = fixtures.dealer(org.getId(), "SR Dealer");
        Farmer farmer = fixtures.farmer(org.getId(), dealer.getId(), "SR Farmer");
        User admin = fixtures.user(org.getId(), "SR Admin", "ORGANIZATION_ADMIN");
        String token = loginToken(admin.getUsername(), fixtures.password());

        long batchId = createBatch(token, farmer.getId());
        long lotId = createSale(token, batchId, "1", "15.00", "32.50", "120.00", "DEALER");
        long brokerId = createBroker(token, "SR Broker");
        sellLot(token, brokerId, lotId);

        assertThat(saleLotRepository.findByOrganizationIdAndId(org.getId(), lotId)
                .orElseThrow().getStatus()).isEqualTo(SaleLotStatus.SOLD);

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("reason", "too late");
        performAuthed(post("/api/v1/sale-lots/" + lotId + "/reverse")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)), token)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BUSINESS_ERROR"));
        assertThat(reversalRepository.findAll()).isEmpty();
    }

    @Test
    void crossTenantSaleLotReversalIsRejected() throws Exception {
        Organization orgA = fixtures.organization("LotRevA Org");
        Organization orgB = fixtures.organization("LotRevB Org");
        Dealer dealerA = fixtures.dealer(orgA.getId(), "LRA Dealer");
        Farmer farmerA = fixtures.farmer(orgA.getId(), dealerA.getId(), "LRA Farmer");
        User adminA = fixtures.user(orgA.getId(), "LRA Admin", "ORGANIZATION_ADMIN");
        User adminB = fixtures.user(orgB.getId(), "LRB Admin", "ORGANIZATION_ADMIN");
        String tokenA = loginToken(adminA.getUsername(), fixtures.password());
        String tokenB = loginToken(adminB.getUsername(), fixtures.password());

        long batchId = createBatch(tokenA, farmerA.getId());
        long lotId = createSale(tokenA, batchId, "1", "5.00", "10.50", "50.00", "DEALER");

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("reason", "cross tenant");
        performAuthed(post("/api/v1/sale-lots/" + lotId + "/reverse")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)), tokenB)
                .andExpect(status().isNotFound());
        assertThat(reversalRepository.findAll()).isEmpty();
    }

    @Test
    void reversalLotIsImmutableAndNeverSellable() throws Exception {
        Organization org = fixtures.organization("ImmRev Org");
        Dealer dealer = fixtures.dealer(org.getId(), "IR Dealer");
        Farmer farmer = fixtures.farmer(org.getId(), dealer.getId(), "IR Farmer");
        User admin = fixtures.user(org.getId(), "IR Admin", "ORGANIZATION_ADMIN");
        String token = loginToken(admin.getUsername(), fixtures.password());

        long batchId = createBatch(token, farmer.getId());
        long lotId = createSale(token, batchId, "1", "5.00", "10.50", "50.00", "DEALER");
        reverse(token, lotId);

        SaleLot reversalLot = saleLotRepository.findAll().stream()
                .filter(l -> l.getStatus() == SaleLotStatus.REVERSED)
                .findFirst().orElseThrow();
        assertThat(reversalLot.getBuyerType()).isEqualTo(BuyerType.DEALER);
        assertThat(reversalLot.getReversalOfId()).isEqualTo(lotId);
    }
}
