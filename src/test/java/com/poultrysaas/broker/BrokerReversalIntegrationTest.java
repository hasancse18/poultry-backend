package com.poultrysaas.broker;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.poultrysaas.broker.entity.BrokerLedgerEntry;
import com.poultrysaas.broker.entity.BrokerLedgerEntryType;
import com.poultrysaas.broker.entity.BrokerPaymentStatus;
import com.poultrysaas.broker.repository.BrokerLedgerEntryRepository;
import com.poultrysaas.broker.repository.BrokerPaymentRepository;
import com.poultrysaas.broker.repository.BrokerSaleRepository;
import com.poultrysaas.common.AbstractIntegrationTest;
import com.poultrysaas.dealer.entity.Dealer;
import com.poultrysaas.farmer.entity.Farmer;
import com.poultrysaas.organization.entity.Organization;
import com.poultrysaas.reversal.repository.TransactionReversalRepository;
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

class BrokerReversalIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private BrokerSaleRepository brokerSaleRepository;

    @Autowired
    private BrokerPaymentRepository brokerPaymentRepository;

    @Autowired
    private BrokerLedgerEntryRepository brokerLedgerEntryRepository;

    @Autowired
    private SaleLotRepository saleLotRepository;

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

    private long createSaleLot(String token, long batchId, String serial, String pieces, String weight,
                               String unitPrice) throws Exception {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("batchId", batchId);
        body.put("serialNumber", serial);
        body.put("pieces", pieces);
        body.put("weight", weight);
        body.put("unitPrice", unitPrice);
        body.put("saleDate", LocalDate.now().toString());
        body.put("buyerType", "DEALER");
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

    private long sellLot(String token, long brokerId, long lotId, String sellingPrice) throws Exception {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("saleLotId", lotId);
        item.put("sellingPrice", sellingPrice);
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("saleDate", LocalDate.now().toString());
        body.put("items", List.of(item));
        String response = performAuthed(post("/api/v1/brokers/" + brokerId + "/sales")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)), token)
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).path("data").get(0).path("id").asLong();
    }

    private long createBrokerPayment(String token, long brokerId, long dealerId, String amount,
                                     String method, String reference) throws Exception {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("dealerId", dealerId);
        body.put("amount", amount);
        body.put("paymentMethod", method);
        body.put("referenceNumber", reference);
        body.put("paymentDate", LocalDate.now().toString());
        String response = performAuthed(post("/api/v1/brokers/" + brokerId + "/payments")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)), token)
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).path("data").path("id").asLong();
    }

    private void reverseSale(String token, long brokerId, long saleId) throws Exception {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("reason", "Recorded in error");
        performAuthed(post("/api/v1/brokers/" + brokerId + "/sales/" + saleId + "/reverse")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)), token);
    }

    private void reversePayment(String token, long brokerId, long paymentId) throws Exception {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("reason", "Recorded in error");
        performAuthed(post("/api/v1/brokers/" + brokerId + "/payments/" + paymentId + "/reverse")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)), token);
    }

    @Test
    void reverseSaleRestoresLotAndBrokerOutstanding() throws Exception {
        Organization org = fixtures.organization("BSaleRev Org");
        Dealer dealer = fixtures.dealer(org.getId(), "BSR Dealer");
        Farmer farmer = fixtures.farmer(org.getId(), dealer.getId(), "BSR Farmer");
        User admin = fixtures.user(org.getId(), "BSR Admin", "ORGANIZATION_ADMIN");
        String token = loginToken(admin.getUsername(), fixtures.password());
        long batchId = createBatch(token, farmer.getId());
        long lotId = createSaleLot(token, batchId, "1", "15.00", "32.50", "120.00");
        long brokerId = createBroker(token, "BSR Broker");

        long saleId = sellLot(token, brokerId, lotId, "150.00");
        getAuthed(token, "/api/v1/brokers/" + brokerId + "/outstanding")
                .andExpect(jsonPath("$.data.outstandingAmount").value(4875.00));
        getAuthed(token, "/api/v1/sale-lots/" + lotId)
                .andExpect(jsonPath("$.data.status").value("SOLD"));

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("reason", "Recorded in error");
        performAuthed(post("/api/v1/brokers/" + brokerId + "/sales/" + saleId + "/reverse")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)), token)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.reversalOfId").value(saleId))
                .andExpect(jsonPath("$.data.reversalReason").value("Recorded in error"))
                .andExpect(jsonPath("$.data.reversedBy").value(admin.getUsername()));

        getAuthed(token, "/api/v1/brokers/" + brokerId + "/outstanding")
                .andExpect(jsonPath("$.data.outstandingAmount").value(0.0));
        getAuthed(token, "/api/v1/sale-lots/" + lotId)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("AVAILABLE"));

        List<BrokerLedgerEntry> entries = brokerLedgerEntryRepository.findAll();
        assertThat(entries).hasSize(2);
        assertThat(entries).anyMatch(e -> e.getEntryType() == BrokerLedgerEntryType.DEBIT);
        assertThat(entries).anyMatch(e -> e.getEntryType() == BrokerLedgerEntryType.CREDIT);
        assertThat(reversalRepository.findAll()).hasSize(1);

        assertThat(saleLotRepository.findByOrganizationIdAndId(org.getId(), lotId)
                .orElseThrow().getStatus()).isEqualTo(SaleLotStatus.AVAILABLE);
    }

    @Test
    void reversedLotCanBeSoldAgain() throws Exception {
        Organization org = fixtures.organization("Resell Rev Org");
        Dealer dealer = fixtures.dealer(org.getId(), "RS Dealer");
        Farmer farmer = fixtures.farmer(org.getId(), dealer.getId(), "RS Farmer");
        User admin = fixtures.user(org.getId(), "RS Admin", "ORGANIZATION_ADMIN");
        String token = loginToken(admin.getUsername(), fixtures.password());
        long batchId = createBatch(token, farmer.getId());
        long lotId = createSaleLot(token, batchId, "1", "15.00", "32.50", "120.00");
        long brokerA = createBroker(token, "Resell Broker A");
        long brokerB = createBroker(token, "Resell Broker B");

        long firstSaleId = sellLot(token, brokerA, lotId, "150.00");
        reverseSale(token, brokerA, firstSaleId);
        getAuthed(token, "/api/v1/brokers/" + brokerA + "/outstanding")
                .andExpect(jsonPath("$.data.outstandingAmount").value(0.0));

        long secondSaleId = sellLot(token, brokerB, lotId, "160.00");
        getAuthed(token, "/api/v1/brokers/" + brokerB + "/outstanding")
                .andExpect(jsonPath("$.data.outstandingAmount").value(5200.00));
        getAuthed(token, "/api/v1/sale-lots/" + lotId)
                .andExpect(jsonPath("$.data.status").value("SOLD"));
        getAuthed(token, "/api/v1/sale-lots/" + lotId)
                .andExpect(jsonPath("$.data.brokerName").value("Resell Broker B"));

        assertThat(brokerSaleRepository.findAll()).hasSize(3);
        assertThat(brokerSaleRepository.findByOrganizationIdAndId(org.getId(), secondSaleId)
                .orElseThrow().getReversalOfId()).isNull();
    }

    @Test
    void doubleReversalOfBrokerSaleIsRejected() throws Exception {
        Organization org = fixtures.organization("DblBSale Org");
        Dealer dealer = fixtures.dealer(org.getId(), "DBS Dealer");
        Farmer farmer = fixtures.farmer(org.getId(), dealer.getId(), "DBS Farmer");
        User admin = fixtures.user(org.getId(), "DBS Admin", "ORGANIZATION_ADMIN");
        String token = loginToken(admin.getUsername(), fixtures.password());
        long batchId = createBatch(token, farmer.getId());
        long lotId = createSaleLot(token, batchId, "1", "15.00", "32.50", "120.00");
        long brokerId = createBroker(token, "DBS Broker");

        long saleId = sellLot(token, brokerId, lotId, "150.00");
        reverseSale(token, brokerId, saleId);
        assertThat(reversalRepository.findAll()).hasSize(1);

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("reason", "again");
        performAuthed(post("/api/v1/brokers/" + brokerId + "/sales/" + saleId + "/reverse")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)), token)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BUSINESS_ERROR"));
        assertThat(reversalRepository.findAll()).hasSize(1);
        getAuthed(token, "/api/v1/brokers/" + brokerId + "/outstanding")
                .andExpect(jsonPath("$.data.outstandingAmount").value(0.0));
    }

    @Test
    void reversePaymentRestoresBrokerOutstanding() throws Exception {
        Organization org = fixtures.organization("BPayRev Org");
        Dealer dealer = fixtures.dealer(org.getId(), "BPR Dealer");
        Farmer farmer = fixtures.farmer(org.getId(), dealer.getId(), "BPR Farmer");
        User admin = fixtures.user(org.getId(), "BPR Admin", "ORGANIZATION_ADMIN");
        String token = loginToken(admin.getUsername(), fixtures.password());
        long batchId = createBatch(token, farmer.getId());
        long lotId = createSaleLot(token, batchId, "1", "15.00", "32.50", "120.00");
        long brokerId = createBroker(token, "BPR Broker");

        sellLot(token, brokerId, lotId, "150.00");
        long paymentId = createBrokerPayment(token, brokerId, dealer.getId(), "2000.00", "CASH", null);
        getAuthed(token, "/api/v1/brokers/" + brokerId + "/outstanding")
                .andExpect(jsonPath("$.data.outstandingAmount").value(2875.00));

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("reason", "Recorded in error");
        performAuthed(post("/api/v1/brokers/" + brokerId + "/payments/" + paymentId + "/reverse")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)), token)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("REVERSED"))
                .andExpect(jsonPath("$.data.reversalOfId").value(paymentId))
                .andExpect(jsonPath("$.data.reversalReason").value("Recorded in error"))
                .andExpect(jsonPath("$.data.reversedBy").value(admin.getUsername()));

        getAuthed(token, "/api/v1/brokers/" + brokerId + "/outstanding")
                .andExpect(jsonPath("$.data.outstandingAmount").value(4875.00));

        List<BrokerLedgerEntry> entries = brokerLedgerEntryRepository.findAll();
        assertThat(entries).hasSize(3);
        assertThat(entries).anyMatch(e -> e.getEntryType() == BrokerLedgerEntryType.DEBIT
                && e.getAmount().compareTo(java.math.BigDecimal.valueOf(2000)) == 0);
        assertThat(reversalRepository.findAll()).hasSize(1);

        assertThat(brokerPaymentRepository.findByOrganizationIdAndId(org.getId(), paymentId)
                .orElseThrow().getStatus()).isEqualTo(BrokerPaymentStatus.REVERSED);
    }

    @Test
    void doubleReversalOfBrokerPaymentIsRejected() throws Exception {
        Organization org = fixtures.organization("DblBPay Org");
        Dealer dealer = fixtures.dealer(org.getId(), "DBP Dealer");
        Farmer farmer = fixtures.farmer(org.getId(), dealer.getId(), "DBP Farmer");
        User admin = fixtures.user(org.getId(), "DBP Admin", "ORGANIZATION_ADMIN");
        String token = loginToken(admin.getUsername(), fixtures.password());
        long batchId = createBatch(token, farmer.getId());
        long lotId = createSaleLot(token, batchId, "1", "15.00", "32.50", "120.00");
        long brokerId = createBroker(token, "DBP Broker");

        sellLot(token, brokerId, lotId, "150.00");
        long paymentId = createBrokerPayment(token, brokerId, dealer.getId(), "2000.00", "CASH", null);
        reversePayment(token, brokerId, paymentId);
        assertThat(reversalRepository.findAll()).hasSize(1);

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("reason", "again");
        performAuthed(post("/api/v1/brokers/" + brokerId + "/payments/" + paymentId + "/reverse")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)), token)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_PAYMENT"));
        assertThat(reversalRepository.findAll()).hasSize(1);
        getAuthed(token, "/api/v1/brokers/" + brokerId + "/outstanding")
                .andExpect(jsonPath("$.data.outstandingAmount").value(4875.00));
    }

    @Test
    void crossTenantBrokerReversalIsRejected() throws Exception {
        Organization orgA = fixtures.organization("BRevA Org");
        Organization orgB = fixtures.organization("BRevB Org");
        Dealer dealerA = fixtures.dealer(orgA.getId(), "BRA Dealer");
        Farmer farmerA = fixtures.farmer(orgA.getId(), dealerA.getId(), "BRA Farmer");
        User adminA = fixtures.user(orgA.getId(), "BRA Admin", "ORGANIZATION_ADMIN");
        User adminB = fixtures.user(orgB.getId(), "BRB Admin", "ORGANIZATION_ADMIN");
        String tokenA = loginToken(adminA.getUsername(), fixtures.password());
        String tokenB = loginToken(adminB.getUsername(), fixtures.password());
        long batchId = createBatch(tokenA, farmerA.getId());
        long lotId = createSaleLot(tokenA, batchId, "1", "15.00", "32.50", "120.00");
        long brokerId = createBroker(tokenA, "BRA Broker");
        long saleId = sellLot(tokenA, brokerId, lotId, "150.00");
        long paymentId = createBrokerPayment(tokenA, brokerId, dealerA.getId(), "2000.00", "CASH", null);

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("reason", "cross tenant");
        performAuthed(post("/api/v1/brokers/" + brokerId + "/sales/" + saleId + "/reverse")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)), tokenB)
                .andExpect(status().isNotFound());
        performAuthed(post("/api/v1/brokers/" + brokerId + "/payments/" + paymentId + "/reverse")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)), tokenB)
                .andExpect(status().isNotFound());
        assertThat(reversalRepository.findAll()).isEmpty();
    }
}
