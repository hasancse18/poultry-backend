package com.poultrysaas.payment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.poultrysaas.common.AbstractIntegrationTest;
import com.poultrysaas.dealer.entity.Dealer;
import com.poultrysaas.farmer.entity.Farmer;
import com.poultrysaas.ledger.entity.LedgerEntry;
import com.poultrysaas.ledger.entity.LedgerEntryType;
import com.poultrysaas.ledger.repository.LedgerEntryRepository;
import com.poultrysaas.organization.entity.Organization;
import com.poultrysaas.payment.repository.PaymentRepository;
import com.poultrysaas.user.entity.User;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;

class FarmerPaymentIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private PaymentRepository paymentRepository;

    @Autowired
    private LedgerEntryRepository ledgerEntryRepository;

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

    private long createSaleLot(String token, long batchId) throws Exception {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("batchId", batchId);
        body.put("serialNumber", "1");
        body.put("pieces", "15.00");
        body.put("weight", "32.50");
        body.put("unitPrice", "120.00");
        body.put("saleDate", LocalDate.now().toString());
        body.put("buyerType", "DEALER");
        String response = performAuthed(post("/api/v1/sale-lots")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)), token)
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).path("data").path("id").asLong();
    }

    private void createPayment(String token, long farmerId, long dealerId, String amount,
                               String method, String reference) throws Exception {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("dealerId", dealerId);
        body.put("amount", amount);
        body.put("paymentMethod", method);
        body.put("referenceNumber", reference);
        body.put("paymentDate", LocalDate.now().toString());
        performAuthed(post("/api/v1/farmers/" + farmerId + "/payments")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)), token)
                .andExpect(status().isOk());
    }

    @Test
    void farmerPaymentCreatesCreditAndReducesOutstanding() throws Exception {
        Organization org = fixtures.organization("FPay Org");
        Dealer dealer = fixtures.dealer(org.getId(), "FPay Dealer");
        Farmer farmer = fixtures.farmer(org.getId(), dealer.getId(), "FPay Farmer");
        User admin = fixtures.user(org.getId(), "FPay Admin", "ORGANIZATION_ADMIN");
        String token = loginToken(admin.getUsername(), fixtures.password());
        long batchId = createBatch(token, farmer.getId());
        createSaleLot(token, batchId);

        getAuthed(token, "/api/v1/farmers/" + farmer.getId() + "/outstanding")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.outstandingAmount").value(-3900.00));

        createPayment(token, farmer.getId(), dealer.getId(), "1500.00", "CASH", null);

        String ledgerResponse = getAuthed(token, "/api/v1/farmers/" + farmer.getId() + "/ledger")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(2))
                .andReturn().getResponse().getContentAsString();
        assertThat(ledgerResponse).contains("\"paymentId\"");

        getAuthed(token, "/api/v1/farmers/" + farmer.getId() + "/outstanding")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.outstandingAmount").value(-5400.00));

        assertThat(paymentRepository.findAll()).hasSize(1);
        List<LedgerEntry> credits = ledgerEntryRepository.findAll();
        assertThat(credits).hasSize(2);
        assertThat(credits.stream().map(LedgerEntry::getEntryType))
                .allMatch(type -> type == LedgerEntryType.CREDIT);
        assertThat(credits).anyMatch(e -> e.getPaymentId() != null);
    }

    @Test
    void bankPaymentRequiresReferenceNumber() throws Exception {
        Organization org = fixtures.organization("BReq Org");
        Dealer dealer = fixtures.dealer(org.getId(), "BReq Dealer");
        Farmer farmer = fixtures.farmer(org.getId(), dealer.getId(), "BReq Farmer");
        User admin = fixtures.user(org.getId(), "BReq Admin", "ORGANIZATION_ADMIN");
        String token = loginToken(admin.getUsername(), fixtures.password());

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("dealerId", dealer.getId());
        body.put("amount", "1000.00");
        body.put("paymentMethod", "BANK");
        body.put("paymentDate", LocalDate.now().toString());
        performAuthed(post("/api/v1/farmers/" + farmer.getId() + "/payments")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)), token)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_PAYMENT"));
        assertThat(paymentRepository.findAll()).isEmpty();
        assertThat(ledgerEntryRepository.findAll()).isEmpty();
    }

    @Test
    void zeroOrNegativePaymentIsRejected() throws Exception {
        Organization org = fixtures.organization("Zero Pay Org");
        Dealer dealer = fixtures.dealer(org.getId(), "ZP Dealer");
        Farmer farmer = fixtures.farmer(org.getId(), dealer.getId(), "ZP Farmer");
        User admin = fixtures.user(org.getId(), "ZP Admin", "ORGANIZATION_ADMIN");
        String token = loginToken(admin.getUsername(), fixtures.password());

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("dealerId", dealer.getId());
        body.put("amount", "-5.00");
        body.put("paymentMethod", "CASH");
        body.put("paymentDate", LocalDate.now().toString());
        performAuthed(post("/api/v1/farmers/" + farmer.getId() + "/payments")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)), token)
                .andExpect(status().isBadRequest());
        assertThat(paymentRepository.findAll()).isEmpty();
    }

    @Test
    void paymentToDealerOutsideTenantIsRejected() throws Exception {
        Organization org = fixtures.organization("Cross Pay Org");
        Dealer dealer = fixtures.dealer(org.getId(), "CP Dealer");
        Farmer farmer = fixtures.farmer(org.getId(), dealer.getId(), "CP Farmer");
        User admin = fixtures.user(org.getId(), "CP Admin", "ORGANIZATION_ADMIN");
        String token = loginToken(admin.getUsername(), fixtures.password());
        Organization otherOrg = fixtures.organization("Other Pay Org");
        Dealer otherDealer = fixtures.dealer(otherOrg.getId(), "Other Dealer");

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("dealerId", otherDealer.getId());
        body.put("amount", "1000.00");
        body.put("paymentMethod", "CASH");
        body.put("paymentDate", LocalDate.now().toString());
        performAuthed(post("/api/v1/farmers/" + farmer.getId() + "/payments")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)), token)
                .andExpect(status().isBadRequest());
        assertThat(paymentRepository.findAll()).isEmpty();
    }

    @Test
    void scopedDealerCanOnlyPayOwnFarmerAndOwnDealer() throws Exception {
        Organization org = fixtures.organization("Scoped Pay Org");
        Dealer dealer = fixtures.dealer(org.getId(), "SP Dealer");
        Farmer farmer = fixtures.farmer(org.getId(), dealer.getId(), "SP Farmer");
        Dealer otherDealer = fixtures.dealer(org.getId(), "SP Other Dealer");
        User dealerUser = fixtures.dealerUser(org.getId(), dealer.getId(), "SP Dealer User");
        String token = loginToken(dealerUser.getUsername(), fixtures.password());

        createPayment(token, farmer.getId(), dealer.getId(), "800.00", "CASH", null);
        assertThat(paymentRepository.findAll()).hasSize(1);

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("dealerId", otherDealer.getId());
        body.put("amount", "500.00");
        body.put("paymentMethod", "CASH");
        body.put("paymentDate", LocalDate.now().toString());
        performAuthed(post("/api/v1/farmers/" + farmer.getId() + "/payments")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)), token)
                .andExpect(status().isForbidden());
        assertThat(paymentRepository.findAll()).hasSize(1);
    }

    @Test
    void farmerPaymentsAreTenantIsolated() throws Exception {
        Organization orgA = fixtures.organization("Pay Tenant A");
        Organization orgB = fixtures.organization("Pay Tenant B");
        Dealer dealerA = fixtures.dealer(orgA.getId(), "PTA Dealer");
        Farmer farmerA = fixtures.farmer(orgA.getId(), dealerA.getId(), "PTA Farmer");
        User adminA = fixtures.user(orgA.getId(), "PTA Admin", "ORGANIZATION_ADMIN");
        User adminB = fixtures.user(orgB.getId(), "PTB Admin", "ORGANIZATION_ADMIN");
        String tokenA = loginToken(adminA.getUsername(), fixtures.password());
        String tokenB = loginToken(adminB.getUsername(), fixtures.password());

        createPayment(tokenA, farmerA.getId(), dealerA.getId(), "500.00", "CASH", null);

        getAuthed(tokenB, "/api/v1/farmers/" + farmerA.getId() + "/payments")
                .andExpect(status().isNotFound());
        assertThat(paymentRepository.findAll()).hasSize(1);
    }
}
