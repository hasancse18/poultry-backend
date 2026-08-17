package com.poultrysaas.batch;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.poultrysaas.batch.entity.FarmerBatch;
import com.poultrysaas.batch.repository.FarmerBatchRepository;
import com.poultrysaas.common.AbstractIntegrationTest;
import com.poultrysaas.dealer.entity.Dealer;
import com.poultrysaas.farmer.entity.Farmer;
import com.poultrysaas.organization.entity.Organization;
import com.poultrysaas.organization.entity.OrganizationType;
import com.poultrysaas.user.entity.User;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;

class BatchIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private FarmerBatchRepository batchRepository;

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

    private long createEntry(String token, long batchId, String date, String mortality) throws Exception {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("recordDate", date);
        body.put("mortality", mortality);
        body.put("feedRequired", "10.00");
        body.put("feedConsumed", "9.00");
        body.put("medicineUsage", "1.00");
        body.put("vaccineUsage", "0.50");
        body.put("averageWeight", "1.20");
        body.put("notes", "Daily check");
        String response = performAuthed(post("/api/v1/batches/" + batchId + "/entries")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)), token)
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).path("data").path("id").asLong();
    }

    @Test
    void createBatchGeneratesNumberAndSummary() throws Exception {
        Organization org = fixtures.organization("Batch Create Org");
        Dealer dealer = fixtures.dealer(org.getId(), "Batch Dealer");
        Farmer farmer = fixtures.farmer(org.getId(), dealer.getId(), "Batch Farmer");
        User admin = fixtures.user(org.getId(), "Batch Admin", "ORGANIZATION_ADMIN");
        String token = loginToken(admin.getUsername(), fixtures.password());

        long batchId = createBatch(token, farmer.getId());

        String response = getAuthed(token, "/api/v1/batches/" + batchId)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.farmerName").value("Batch Farmer"))
                .andExpect(jsonPath("$.data.dealerName").value("Batch Dealer"))
                .andExpect(jsonPath("$.data.initialQuantity").value(500.00))
                .andExpect(jsonPath("$.data.currentQuantity").value(500.00))
                .andExpect(jsonPath("$.data.totalMortality").value(0.00))
                .andExpect(jsonPath("$.data.status").value("ACTIVE"))
                .andReturn().getResponse().getContentAsString();
        String batchNumber = objectMapper.readTree(response).path("data").path("batchNumber").asText();
        assertThat(batchNumber).startsWith("BATCH-");
    }

    @Test
    void dailyRecordsUpdateCurrentQuantityAndRejectInvalidMortality() throws Exception {
        Organization org = fixtures.organization("Batch Records Org");
        Dealer dealer = fixtures.dealer(org.getId(), "Rec Dealer");
        Farmer farmer = fixtures.farmer(org.getId(), dealer.getId(), "Rec Farmer");
        User admin = fixtures.user(org.getId(), "Rec Admin", "ORGANIZATION_ADMIN");
        String token = loginToken(admin.getUsername(), fixtures.password());
        long batchId = createBatch(token, farmer.getId());

        createEntry(token, batchId, LocalDate.now().minusDays(3).toString(), "5.00");
        createEntry(token, batchId, LocalDate.now().minusDays(2).toString(), "5.00");

        getAuthed(token, "/api/v1/batches/" + batchId)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.currentQuantity").value(490.00))
                .andExpect(jsonPath("$.data.totalMortality").value(10.00))
                .andExpect(jsonPath("$.data.mortalityRate").value(2.00))
                .andExpect(jsonPath("$.data.totalFeedConsumed").value(18.00))
                .andExpect(jsonPath("$.data.totalMedicineUsage").value(2.00))
                .andExpect(jsonPath("$.data.totalVaccineUsage").value(1.00))
                .andExpect(jsonPath("$.data.latestAverageWeight").value(1.20));

        Map<String, Object> overBody = new LinkedHashMap<>();
        overBody.put("recordDate", LocalDate.now().minusDays(1).toString());
        overBody.put("mortality", "600.00");
        performAuthed(post("/api/v1/batches/" + batchId + "/entries")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(overBody)), token)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BUSINESS_ERROR"));

        getAuthed(token, "/api/v1/batches/" + batchId)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.currentQuantity").value(490.00));
    }

    @Test
    void duplicateDateRecordIsRejected() throws Exception {
        Organization org = fixtures.organization("Dup Record Org");
        Dealer dealer = fixtures.dealer(org.getId(), "DupR Dealer");
        Farmer farmer = fixtures.farmer(org.getId(), dealer.getId(), "DupR Farmer");
        User admin = fixtures.user(org.getId(), "DupR Admin", "ORGANIZATION_ADMIN");
        String token = loginToken(admin.getUsername(), fixtures.password());
        long batchId = createBatch(token, farmer.getId());
        String date = LocalDate.now().minusDays(1).toString();

        createEntry(token, batchId, date, "2.00");
        performAuthed(post("/api/v1/batches/" + batchId + "/entries")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("recordDate", date, "mortality", "3.00"))), token)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BUSINESS_ERROR"));
    }

    @Test
    void updateDailyRecordAdjustsCurrentQuantity() throws Exception {
        Organization org = fixtures.organization("Update Rec Org");
        Dealer dealer = fixtures.dealer(org.getId(), "Upd Dealer");
        Farmer farmer = fixtures.farmer(org.getId(), dealer.getId(), "Upd Farmer");
        User admin = fixtures.user(org.getId(), "Upd Admin", "ORGANIZATION_ADMIN");
        String token = loginToken(admin.getUsername(), fixtures.password());
        long batchId = createBatch(token, farmer.getId());

        long entryId = createEntry(token, batchId, LocalDate.now().minusDays(2).toString(), "10.00");
        getAuthed(token, "/api/v1/batches/" + batchId)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.currentQuantity").value(490.00));

        Map<String, Object> updateBody = new LinkedHashMap<>();
        updateBody.put("recordDate", LocalDate.now().minusDays(2).toString());
        updateBody.put("mortality", "20.00");
        updateBody.put("feedConsumed", "12.00");
        performAuthed(put("/api/v1/batches/" + batchId + "/entries/" + entryId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(updateBody)), token)
                .andExpect(status().isOk());

        getAuthed(token, "/api/v1/batches/" + batchId)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.currentQuantity").value(480.00))
                .andExpect(jsonPath("$.data.totalFeedConsumed").value(12.00));
    }

    @Test
    void farmerSeesOnlyOwnBatchesAndCanRecordOwnEntries() throws Exception {
        Organization org = fixtures.organization("Farmer Scope Org");
        Dealer dealer = fixtures.dealer(org.getId(), "FS Dealer");
        Farmer ownFarmer = fixtures.farmer(org.getId(), dealer.getId(), "Own Farmer");
        Farmer otherFarmer = fixtures.farmer(org.getId(), dealer.getId(), "Other Farmer");
        User admin = fixtures.user(org.getId(), "FS Admin", "ORGANIZATION_ADMIN");
        String adminToken = loginToken(admin.getUsername(), fixtures.password());
        long ownBatch = createBatch(adminToken, ownFarmer.getId());
        createBatch(adminToken, otherFarmer.getId());

        User farmerUser = fixtures.farmerUser(org.getId(), ownFarmer.getId(), "FS Farmer User");
        String farmerToken = loginToken(farmerUser.getUsername(), fixtures.password());

        getAuthed(farmerToken, "/api/v1/batches")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(1))
                .andExpect(jsonPath("$.data.content[0].id").value(ownBatch));

        createEntry(farmerToken, ownBatch, LocalDate.now().minusDays(1).toString(), "1.00");

        getAuthed(farmerToken, "/api/v1/batches/" + ownBatch)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.currentQuantity").value(499.00));

        User otherFarmerUser = fixtures.farmerUser(org.getId(), otherFarmer.getId(), "FS Other Farmer User");
        String otherToken = loginToken(otherFarmerUser.getUsername(), fixtures.password());
        getAuthed(otherToken, "/api/v1/batches/" + ownBatch)
                .andExpect(status().isForbidden());
    }

    @Test
    void farmerCannotCreateBatches() throws Exception {
        Organization org = fixtures.organization("Farmer No Batch Org");
        Dealer dealer = fixtures.dealer(org.getId(), "FNB Dealer");
        Farmer farmer = fixtures.farmer(org.getId(), dealer.getId(), "FNB Farmer");
        User farmerUser = fixtures.farmerUser(org.getId(), farmer.getId(), "FNB Farmer User");
        String token = loginToken(farmerUser.getUsername(), fixtures.password());

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("farmerId", farmer.getId());
        body.put("placementDate", LocalDate.now().toString());
        body.put("initialQuantity", "100.00");
        performAuthed(post("/api/v1/batches")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)), token)
                .andExpect(status().isForbidden());
    }

    @Test
    void dealerMonitorsOwnFarmersBatchesButCannotModify() throws Exception {
        Organization org = fixtures.organization("Dealer Monitor Org");
        Dealer own = fixtures.dealer(org.getId(), "Mon Own Dealer");
        Dealer other = fixtures.dealer(org.getId(), "Mon Other Dealer");
        Farmer ownFarmer = fixtures.farmer(org.getId(), own.getId(), "Mon Own Farmer");
        Farmer otherFarmer = fixtures.farmer(org.getId(), other.getId(), "Mon Other Farmer");
        User admin = fixtures.user(org.getId(), "Mon Admin", "ORGANIZATION_ADMIN");
        String adminToken = loginToken(admin.getUsername(), fixtures.password());
        long ownBatch = createBatch(adminToken, ownFarmer.getId());
        createBatch(adminToken, otherFarmer.getId());

        User dealerUser = fixtures.dealerUser(org.getId(), own.getId(), "Mon Dealer User");
        String dealerToken = loginToken(dealerUser.getUsername(), fixtures.password());

        getAuthed(dealerToken, "/api/v1/batches")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(1))
                .andExpect(jsonPath("$.data.content[0].id").value(ownBatch));

        Map<String, Object> updateBody = new LinkedHashMap<>();
        updateBody.put("status", "SOLD");
        performAuthed(put("/api/v1/batches/" + ownBatch)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(updateBody)), dealerToken)
                .andExpect(status().isForbidden());
    }

    @Test
    void cancelledBatchRejectsNewDailyRecords() throws Exception {
        Organization org = fixtures.organization("Closed Batch Org");
        Dealer dealer = fixtures.dealer(org.getId(), "CB Dealer");
        Farmer farmer = fixtures.farmer(org.getId(), dealer.getId(), "CB Farmer");
        User admin = fixtures.user(org.getId(), "CB Admin", "ORGANIZATION_ADMIN");
        String token = loginToken(admin.getUsername(), fixtures.password());
        long batchId = createBatch(token, farmer.getId());

        Map<String, Object> updateBody = new LinkedHashMap<>();
        updateBody.put("status", "CANCELLED");
        performAuthed(put("/api/v1/batches/" + batchId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(updateBody)), token)
                .andExpect(status().isOk());

        Map<String, Object> entryBody = new LinkedHashMap<>();
        entryBody.put("recordDate", LocalDate.now().toString());
        entryBody.put("mortality", "1.00");
        performAuthed(post("/api/v1/batches/" + batchId + "/entries")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(entryBody)), token)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BUSINESS_ERROR"));
    }

    @Test
    void independentDealerOrgUsesSameBatchApisWithFullDealerManagement() throws Exception {
        Organization org = fixtures.organization("Independent Batch Org", OrganizationType.DEALER);
        Dealer profile = fixtures.dealer(org.getId(), "Ind Profile");
        Farmer farmer = fixtures.farmer(org.getId(), profile.getId(), "Ind Farmer");
        User dealerUser = fixtures.dealerUser(org.getId(), profile.getId(), "Ind Dealer User");
        String token = loginToken(dealerUser.getUsername(), fixtures.password());

        long batchId = createBatch(token, farmer.getId());

        getAuthed(token, "/api/v1/batches/" + batchId)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.farmerName").value("Ind Farmer"))
                .andExpect(jsonPath("$.data.status").value("ACTIVE"));

        createEntry(token, batchId, LocalDate.now().minusDays(1).toString(), "10.00");

        getAuthed(token, "/api/v1/batches/" + batchId)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.currentQuantity").value(490.00))
                .andExpect(jsonPath("$.data.totalMortality").value(10.00));

        Map<String, Object> updateBody = new LinkedHashMap<>();
        updateBody.put("status", "SOLD");
        performAuthed(put("/api/v1/batches/" + batchId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(updateBody)), token)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("SOLD"));

        getAuthed(token, "/api/v1/batches/" + batchId + "/entries")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(1));
    }
}
