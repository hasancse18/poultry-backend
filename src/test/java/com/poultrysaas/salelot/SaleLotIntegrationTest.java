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
import com.poultrysaas.ledger.repository.LedgerEntryRepository;
import com.poultrysaas.organization.entity.Organization;
import com.poultrysaas.salelot.entity.BuyerType;
import com.poultrysaas.salelot.entity.SaleLot;
import com.poultrysaas.salelot.entity.SaleLotStatus;
import com.poultrysaas.salelot.repository.SaleLotRepository;
import com.poultrysaas.user.entity.User;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;

class SaleLotIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private SaleLotRepository saleLotRepository;

    @Autowired
    private FarmerBatchRepository batchRepository;

    @Autowired
    private LedgerEntryRepository ledgerEntryRepository;

    private long createBatch(String token, long farmerId) throws Exception {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("farmerId", farmerId);
        body.put("placementDate", LocalDate.now().minusDays(10).toString());
        body.put("initialQuantity", "500.00");
        body.put("notes", "Test batch");
        String response = performAuthed(post("/api/v1/batches")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)), token)
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).path("data").path("id").asLong();
    }

    private long createSale(String token, long batchId, String serial, String pieces, String weight,
                            String unitPrice, String buyerType, String buyerName, String buyerPhone) throws Exception {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("batchId", batchId);
        body.put("serialNumber", serial);
        body.put("pieces", pieces);
        body.put("weight", weight);
        body.put("unitPrice", unitPrice);
        body.put("saleDate", LocalDate.now().toString());
        body.put("buyerType", buyerType);
        body.put("buyerName", buyerName);
        body.put("buyerPhone", buyerPhone);
        String response = performAuthed(post("/api/v1/sale-lots")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)), token)
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).path("data").path("id").asLong();
    }

    @Test
    void farmerSaleToDealerCreatesLotReducesBatchAndCreditsLedger() throws Exception {
        Organization org = fixtures.organization("Sale Lot Org");
        Dealer dealer = fixtures.dealer(org.getId(), "SL Dealer");
        Farmer farmer = fixtures.farmer(org.getId(), dealer.getId(), "SL Farmer");
        User admin = fixtures.user(org.getId(), "SL Admin", "ORGANIZATION_ADMIN");
        String token = loginToken(admin.getUsername(), fixtures.password());
        long batchId = createBatch(token, farmer.getId());

        long lotId = createSale(token, batchId, "1", "15.00", "32.50", "120.00", "DEALER", null, null);

        getAuthed(token, "/api/v1/sale-lots/" + lotId)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.serialNumber").value("1"))
                .andExpect(jsonPath("$.data.pieces").value(15.00))
                .andExpect(jsonPath("$.data.weight").value(32.50))
                .andExpect(jsonPath("$.data.totalAmount").value(3900.00))
                .andExpect(jsonPath("$.data.buyerType").value("DEALER"))
                .andExpect(jsonPath("$.data.status").value("AVAILABLE"))
                .andExpect(jsonPath("$.data.farmerName").value("SL Farmer"));

        FarmerBatch batch = batchRepository.findByOrganizationIdAndId(org.getId(), batchId).orElseThrow();
        assertThat(batch.getCurrentQuantity()).isEqualByComparingTo("485.00");

        assertThat(ledgerEntryRepository.findAll()).hasSize(1);
        getAuthed(token, "/api/v1/farmers/" + farmer.getId() + "/ledger")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[0].entryType").value("CREDIT"))
                .andExpect(jsonPath("$.data.content[0].amount").value(3900.00));
    }

    @Test
    void serialsAreTrackedPerBatchAndAutoAssigned() throws Exception {
        Organization org = fixtures.organization("Serial Org");
        Dealer dealer = fixtures.dealer(org.getId(), "Ser Dealer");
        Farmer farmer = fixtures.farmer(org.getId(), dealer.getId(), "Ser Farmer");
        User admin = fixtures.user(org.getId(), "Ser Admin", "ORGANIZATION_ADMIN");
        String token = loginToken(admin.getUsername(), fixtures.password());
        long batchId = createBatch(token, farmer.getId());

        createSale(token, batchId, "1", "15.00", "32.50", "120.00", "DEALER", null, null);
        createSale(token, batchId, "2", "15.00", "31.80", "120.00", "DEALER", null, null);
        createSale(token, batchId, "3", "10.00", "21.40", "120.00", "DEALER", null, null);

        getAuthed(token, "/api/v1/sale-lots?batchId=" + batchId)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(3))
                .andExpect(jsonPath("$.data.content[0].serialNumber").value("3"))
                .andExpect(jsonPath("$.data.content[1].serialNumber").value("2"))
                .andExpect(jsonPath("$.data.content[2].serialNumber").value("1"));
    }

    @Test
    void duplicateSerialNumberRejected() throws Exception {
        Organization org = fixtures.organization("Dup Serial Org");
        Dealer dealer = fixtures.dealer(org.getId(), "DS Dealer");
        Farmer farmer = fixtures.farmer(org.getId(), dealer.getId(), "DS Farmer");
        User admin = fixtures.user(org.getId(), "DS Admin", "ORGANIZATION_ADMIN");
        String token = loginToken(admin.getUsername(), fixtures.password());
        long batchId = createBatch(token, farmer.getId());

        createSale(token, batchId, "1", "15.00", "32.50", "120.00", "DEALER", null, null);
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("batchId", batchId);
        body.put("serialNumber", "1");
        body.put("pieces", "10.00");
        body.put("weight", "20.00");
        body.put("unitPrice", "120.00");
        body.put("saleDate", LocalDate.now().toString());
        body.put("buyerType", "DEALER");
        performAuthed(post("/api/v1/sale-lots")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)), token)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BUSINESS_ERROR"));

        assertThat(saleLotRepository.findAll()).hasSize(1);
    }

    @Test
    void oversellingMoreThanBatchAvailabilityRejectedAndBatchUnchanged() throws Exception {
        Organization org = fixtures.organization("Oversell Org");
        Dealer dealer = fixtures.dealer(org.getId(), "OS Dealer");
        Farmer farmer = fixtures.farmer(org.getId(), dealer.getId(), "OS Farmer");
        User admin = fixtures.user(org.getId(), "OS Admin", "ORGANIZATION_ADMIN");
        String token = loginToken(admin.getUsername(), fixtures.password());
        long batchId = createBatch(token, farmer.getId());

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("batchId", batchId);
        body.put("serialNumber", "1");
        body.put("pieces", "600.00");
        body.put("weight", "1000.00");
        body.put("unitPrice", "120.00");
        body.put("saleDate", LocalDate.now().toString());
        body.put("buyerType", "DEALER");
        performAuthed(post("/api/v1/sale-lots")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)), token)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BUSINESS_ERROR"));

        FarmerBatch batch = batchRepository.findByOrganizationIdAndId(org.getId(), batchId).orElseThrow();
        assertThat(batch.getCurrentQuantity()).isEqualByComparingTo("500.00");
        assertThat(saleLotRepository.findAll()).isEmpty();
        assertThat(ledgerEntryRepository.findAll()).isEmpty();
    }

    @Test
    void invalidPiecesWeightOrPriceRejected() throws Exception {
        Organization org = fixtures.organization("Bad Qty Org");
        Dealer dealer = fixtures.dealer(org.getId(), "BQ Dealer");
        Farmer farmer = fixtures.farmer(org.getId(), dealer.getId(), "BQ Farmer");
        User admin = fixtures.user(org.getId(), "BQ Admin", "ORGANIZATION_ADMIN");
        String token = loginToken(admin.getUsername(), fixtures.password());
        long batchId = createBatch(token, farmer.getId());

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("batchId", batchId);
        body.put("serialNumber", "1");
        body.put("pieces", "0.00");
        body.put("weight", "20.00");
        body.put("unitPrice", "120.00");
        body.put("saleDate", LocalDate.now().toString());
        body.put("buyerType", "DEALER");
        performAuthed(post("/api/v1/sale-lots")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)), token)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test
    void externalSaleStoresBuyerCreatesNoLedgerAndIsViewableByDealer() throws Exception {
        Organization org = fixtures.organization("External Org");
        Dealer dealer = fixtures.dealer(org.getId(), "Ext Dealer");
        Farmer farmer = fixtures.farmer(org.getId(), dealer.getId(), "Ext Farmer");
        User admin = fixtures.user(org.getId(), "Ext Admin", "ORGANIZATION_ADMIN");
        String token = loginToken(admin.getUsername(), fixtures.password());
        long batchId = createBatch(token, farmer.getId());

        long lotId = createSale(token, batchId, "1", "10.00", "20.00", "130.00",
                "EXTERNAL", "Buyer One", "0199000000");

        getAuthed(token, "/api/v1/sale-lots/" + lotId)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.buyerType").value("EXTERNAL"))
                .andExpect(jsonPath("$.data.status").value("EXTERNAL"))
                .andExpect(jsonPath("$.data.buyerName").value("Buyer One"))
                .andExpect(jsonPath("$.data.buyerPhone").value("0199000000"));

        FarmerBatch batch = batchRepository.findByOrganizationIdAndId(org.getId(), batchId).orElseThrow();
        assertThat(batch.getCurrentQuantity()).isEqualByComparingTo("490.00");
        assertThat(ledgerEntryRepository.findAll()).isEmpty();

        getAuthed(token, "/api/v1/sale-lots")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(1))
                .andExpect(jsonPath("$.data.content[0].buyerType").value("EXTERNAL"));
    }

    @Test
    void externalSaleRequiresBuyerNameAndPhone() throws Exception {
        Organization org = fixtures.organization("Ext Required Org");
        Dealer dealer = fixtures.dealer(org.getId(), "ER Dealer");
        Farmer farmer = fixtures.farmer(org.getId(), dealer.getId(), "ER Farmer");
        User admin = fixtures.user(org.getId(), "ER Admin", "ORGANIZATION_ADMIN");
        String token = loginToken(admin.getUsername(), fixtures.password());
        long batchId = createBatch(token, farmer.getId());

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("batchId", batchId);
        body.put("serialNumber", "1");
        body.put("pieces", "10.00");
        body.put("weight", "20.00");
        body.put("unitPrice", "130.00");
        body.put("saleDate", LocalDate.now().toString());
        body.put("buyerType", "EXTERNAL");
        performAuthed(post("/api/v1/sale-lots")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)), token)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BUSINESS_ERROR"));
    }

    @Test
    void farmerScopeShowsOnlyOwnLots() throws Exception {
        Organization org = fixtures.organization("Farmer Scope Org");
        Dealer dealer = fixtures.dealer(org.getId(), "FS Dealer");
        Farmer farmerA = fixtures.farmer(org.getId(), dealer.getId(), "FS Farmer A");
        Farmer farmerB = fixtures.farmer(org.getId(), dealer.getId(), "FS Farmer B");
        User admin = fixtures.user(org.getId(), "FS Admin", "ORGANIZATION_ADMIN");
        String adminToken = loginToken(admin.getUsername(), fixtures.password());
        long batchA = createBatch(adminToken, farmerA.getId());
        long batchB = createBatch(adminToken, farmerB.getId());
        createSale(adminToken, batchA, "1", "10.00", "20.00", "120.00", "DEALER", null, null);
        createSale(adminToken, batchB, "1", "10.00", "20.00", "120.00", "DEALER", null, null);

        User farmerUser = fixtures.farmerUser(org.getId(), farmerA.getId(), "FS Farmer User");
        String farmerToken = loginToken(farmerUser.getUsername(), fixtures.password());

        getAuthed(farmerToken, "/api/v1/sale-lots")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(1))
                .andExpect(jsonPath("$.data.content[0].farmerId").value(farmerA.getId()));

        getAuthed(farmerToken, "/api/v1/sale-lots?batchId=" + batchB)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(0));
    }

    @Test
    void farmerCannotRecordSaleOnAnotherFarmersBatch() throws Exception {
        Organization org = fixtures.organization("Other Batch Org");
        Dealer dealer = fixtures.dealer(org.getId(), "OB Dealer");
        Farmer farmerA = fixtures.farmer(org.getId(), dealer.getId(), "OB Farmer A");
        Farmer farmerB = fixtures.farmer(org.getId(), dealer.getId(), "OB Farmer B");
        User admin = fixtures.user(org.getId(), "OB Admin", "ORGANIZATION_ADMIN");
        String adminToken = loginToken(admin.getUsername(), fixtures.password());
        long batchA = createBatch(adminToken, farmerA.getId());
        long batchB = createBatch(adminToken, farmerB.getId());

        User farmerUser = fixtures.farmerUser(org.getId(), farmerA.getId(), "OB Farmer User");
        String farmerToken = loginToken(farmerUser.getUsername(), fixtures.password());

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("batchId", batchB);
        body.put("serialNumber", "1");
        body.put("pieces", "10.00");
        body.put("weight", "20.00");
        body.put("unitPrice", "120.00");
        body.put("saleDate", LocalDate.now().toString());
        body.put("buyerType", "DEALER");
        performAuthed(post("/api/v1/sale-lots")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)), farmerToken)
                .andExpect(status().isForbidden());
    }

    @Test
    void dealerSeesOnlyOwnFarmersLots() throws Exception {
        Organization org = fixtures.organization("Dealer Scope Org");
        Dealer dealerA = fixtures.dealer(org.getId(), "DSL Dealer A");
        Dealer dealerB = fixtures.dealer(org.getId(), "DSL Dealer B");
        Farmer farmerA = fixtures.farmer(org.getId(), dealerA.getId(), "DSL Farmer A");
        Farmer farmerB = fixtures.farmer(org.getId(), dealerB.getId(), "DSL Farmer B");
        User admin = fixtures.user(org.getId(), "DSL Admin", "ORGANIZATION_ADMIN");
        String adminToken = loginToken(admin.getUsername(), fixtures.password());
        long batchA = createBatch(adminToken, farmerA.getId());
        long batchB = createBatch(adminToken, farmerB.getId());
        createSale(adminToken, batchA, "1", "10.00", "20.00", "120.00", "DEALER", null, null);
        createSale(adminToken, batchB, "1", "10.00", "20.00", "120.00", "DEALER", null, null);

        User dealerUser = fixtures.dealerUser(org.getId(), dealerA.getId(), "DSL Dealer User");
        String dealerToken = loginToken(dealerUser.getUsername(), fixtures.password());

        getAuthed(dealerToken, "/api/v1/sale-lots")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(1))
                .andExpect(jsonPath("$.data.content[0].dealerId").value(dealerA.getId()));
    }

    @Test
    void batchPiecesMustNotExceedCurrentQuantityAcrossMultipleSales() throws Exception {
        Organization org = fixtures.organization("Multi Sale Org");
        Dealer dealer = fixtures.dealer(org.getId(), "MS Dealer");
        Farmer farmer = fixtures.farmer(org.getId(), dealer.getId(), "MS Farmer");
        User admin = fixtures.user(org.getId(), "MS Admin", "ORGANIZATION_ADMIN");
        String token = loginToken(admin.getUsername(), fixtures.password());
        long batchId = createBatch(token, farmer.getId());

        createSale(token, batchId, "1", "300.00", "600.00", "120.00", "DEALER", null, null);
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("batchId", batchId);
        body.put("serialNumber", "2");
        body.put("pieces", "250.00");
        body.put("weight", "500.00");
        body.put("unitPrice", "120.00");
        body.put("saleDate", LocalDate.now().toString());
        body.put("buyerType", "DEALER");
        performAuthed(post("/api/v1/sale-lots")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)), token)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BUSINESS_ERROR"));

        FarmerBatch batch = batchRepository.findByOrganizationIdAndId(org.getId(), batchId).orElseThrow();
        assertThat(batch.getCurrentQuantity()).isEqualByComparingTo("200.00");
        assertThat(saleLotRepository.findAll()).hasSize(1);
    }
}
