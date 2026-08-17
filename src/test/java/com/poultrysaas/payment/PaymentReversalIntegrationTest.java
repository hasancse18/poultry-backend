package com.poultrysaas.payment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.poultrysaas.common.AbstractIntegrationTest;
import com.poultrysaas.dealer.entity.Dealer;
import com.poultrysaas.farmer.entity.Farmer;
import com.poultrysaas.ledger.entity.LedgerEntryType;
import com.poultrysaas.ledger.repository.LedgerEntryRepository;
import com.poultrysaas.organization.entity.Organization;
import com.poultrysaas.payment.repository.PaymentRepository;
import com.poultrysaas.reversal.repository.TransactionReversalRepository;
import com.poultrysaas.user.entity.User;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;

class PaymentReversalIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private PaymentRepository paymentRepository;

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

    private long createPayment(String token, long farmerId, long dealerId, String amount,
                               String method, String reference) throws Exception {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("dealerId", dealerId);
        body.put("amount", amount);
        body.put("paymentMethod", method);
        body.put("referenceNumber", reference);
        body.put("paymentDate", LocalDate.now().toString());
        String response = performAuthed(post("/api/v1/farmers/" + farmerId + "/payments")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)), token)
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).path("data").path("id").asLong();
    }

    @Test
    void reverseRestoresOutstandingAndAddsDebitLedger() throws Exception {
        Organization org = fixtures.organization("PayRev Org");
        Dealer dealer = fixtures.dealer(org.getId(), "PR Dealer");
        Farmer farmer = fixtures.farmer(org.getId(), dealer.getId(), "PR Farmer");
        User admin = fixtures.user(org.getId(), "PR Admin", "ORGANIZATION_ADMIN");
        String token = loginToken(admin.getUsername(), fixtures.password());
        long batchId = createBatch(token, farmer.getId());
        createSaleLot(token, batchId);

        getAuthed(token, "/api/v1/farmers/" + farmer.getId() + "/outstanding")
                .andExpect(jsonPath("$.data.outstandingAmount").value(-3900.00));

        long paymentId = createPayment(token, farmer.getId(), dealer.getId(), "1500.00", "CASH", null);
        getAuthed(token, "/api/v1/farmers/" + farmer.getId() + "/outstanding")
                .andExpect(jsonPath("$.data.outstandingAmount").value(-5400.00));

        Map<String, Object> reverseBody = new LinkedHashMap<>();
        reverseBody.put("reason", "Duplicate payment");
        String reverseResponse = performAuthed(
                post("/api/v1/farmers/" + farmer.getId() + "/payments/" + paymentId + "/reverse")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(reverseBody)), token)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.reversalOfId").value(paymentId))
                .andExpect(jsonPath("$.data.status").value("REVERSED"))
                .andReturn().getResponse().getContentAsString();
        long reversalPaymentId = objectMapper.readTree(reverseResponse).path("data").path("id").asLong();

        getAuthed(token, "/api/v1/farmers/" + farmer.getId() + "/outstanding")
                .andExpect(jsonPath("$.data.outstandingAmount").value(-3900.00));

        getAuthed(token, "/api/v1/farmers/" + farmer.getId() + "/ledger")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(3))
                .andExpect(jsonPath("$.data.content[?(@.entryType == 'DEBIT')].amount").value(1500.00))
                .andExpect(jsonPath("$.data.content[?(@.entryType == 'DEBIT')].paymentId").value((int) reversalPaymentId));

        assertThat(paymentRepository.findAll()).hasSize(2);
        assertThat(ledgerEntryRepository.findAll())
                .anyMatch(e -> e.getEntryType() == LedgerEntryType.DEBIT);
        assertThat(reversalRepository.findAll()).anyMatch(r ->
                r.getReversalDocumentId().equals(reversalPaymentId));
    }

    @Test
    void doublePaymentReversalIsRejected() throws Exception {
        Organization org = fixtures.organization("DblPayRev Org");
        Dealer dealer = fixtures.dealer(org.getId(), "DPR Dealer");
        Farmer farmer = fixtures.farmer(org.getId(), dealer.getId(), "DPR Farmer");
        User admin = fixtures.user(org.getId(), "DPR Admin", "ORGANIZATION_ADMIN");
        String token = loginToken(admin.getUsername(), fixtures.password());

        long paymentId = createPayment(token, farmer.getId(), dealer.getId(), "200.00", "CASH", null);

        Map<String, Object> reverseBody = new LinkedHashMap<>();
        reverseBody.put("reason", "first");
        performAuthed(post("/api/v1/farmers/" + farmer.getId() + "/payments/" + paymentId + "/reverse")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(reverseBody)), token)
                .andExpect(status().isOk());

        performAuthed(post("/api/v1/farmers/" + farmer.getId() + "/payments/" + paymentId + "/reverse")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(reverseBody)), token)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_PAYMENT"));

        assertThat(reversalRepository.findAll()).hasSize(1);
        assertThat(paymentRepository.findAll()).hasSize(2);
    }

    @Test
    void crossTenantPaymentReversalIsRejected() throws Exception {
        Organization orgA = fixtures.organization("PRA Org");
        Organization orgB = fixtures.organization("PRB Org");
        Dealer dealerA = fixtures.dealer(orgA.getId(), "PRA Dealer");
        Farmer farmerA = fixtures.farmer(orgA.getId(), dealerA.getId(), "PRA Farmer");
        User adminA = fixtures.user(orgA.getId(), "PRA Admin", "ORGANIZATION_ADMIN");
        User adminB = fixtures.user(orgB.getId(), "PRB Admin", "ORGANIZATION_ADMIN");
        String tokenA = loginToken(adminA.getUsername(), fixtures.password());
        String tokenB = loginToken(adminB.getUsername(), fixtures.password());

        long paymentId = createPayment(tokenA, farmerA.getId(), dealerA.getId(), "300.00", "CASH", null);

        Map<String, Object> reverseBody = new LinkedHashMap<>();
        reverseBody.put("reason", "cross tenant");
        performAuthed(post("/api/v1/farmers/" + farmerA.getId() + "/payments/" + paymentId + "/reverse")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(reverseBody)), tokenB)
                .andExpect(status().isNotFound());
        assertThat(reversalRepository.findAll()).isEmpty();
    }

    @Test
    void reversalPaymentCannotBeReversed() throws Exception {
        Organization org = fixtures.organization("RRPay Org");
        Dealer dealer = fixtures.dealer(org.getId(), "RRP Dealer");
        Farmer farmer = fixtures.farmer(org.getId(), dealer.getId(), "RRP Farmer");
        User admin = fixtures.user(org.getId(), "RRP Admin", "ORGANIZATION_ADMIN");
        String token = loginToken(admin.getUsername(), fixtures.password());

        long paymentId = createPayment(token, farmer.getId(), dealer.getId(), "100.00", "CASH", null);
        Map<String, Object> reverseBody = new LinkedHashMap<>();
        reverseBody.put("reason", "why not");
        String reverseResponse = performAuthed(
                post("/api/v1/farmers/" + farmer.getId() + "/payments/" + paymentId + "/reverse")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(reverseBody)), token)
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        long reversalPaymentId = objectMapper.readTree(reverseResponse).path("data").path("id").asLong();

        performAuthed(post("/api/v1/farmers/" + farmer.getId() + "/payments/" + reversalPaymentId + "/reverse")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(reverseBody)), token)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_PAYMENT"));
        assertThat(reversalRepository.findAll()).hasSize(1);
    }
}
