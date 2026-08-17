package com.poultrysaas.broker;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.poultrysaas.broker.entity.Broker;
import com.poultrysaas.broker.entity.BrokerLedgerEntry;
import com.poultrysaas.broker.entity.BrokerSale;
import com.poultrysaas.broker.repository.BrokerLedgerEntryRepository;
import com.poultrysaas.broker.repository.BrokerRepository;
import com.poultrysaas.broker.repository.BrokerSaleRepository;
import com.poultrysaas.common.AbstractIntegrationTest;
import com.poultrysaas.dealer.entity.Dealer;
import com.poultrysaas.farmer.entity.Farmer;
import com.poultrysaas.organization.entity.Organization;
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

class BrokerIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private BrokerRepository brokerRepository;

    @Autowired
    private BrokerSaleRepository brokerSaleRepository;

    @Autowired
    private BrokerLedgerEntryRepository brokerLedgerEntryRepository;

    @Autowired
    private SaleLotRepository saleLotRepository;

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

    private void sellLot(String token, long brokerId, long lotId, String sellingPrice) throws Exception {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("saleLotId", lotId);
        item.put("sellingPrice", sellingPrice);
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("saleDate", LocalDate.now().toString());
        body.put("items", List.of(item));
        performAuthed(post("/api/v1/brokers/" + brokerId + "/sales")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)), token)
                .andExpect(status().isOk());
    }

    private void createBrokerPayment(String token, long brokerId, long dealerId, String amount,
                                     String method, String reference) throws Exception {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("dealerId", dealerId);
        body.put("amount", amount);
        body.put("paymentMethod", method);
        body.put("referenceNumber", reference);
        body.put("paymentDate", LocalDate.now().toString());
        performAuthed(post("/api/v1/brokers/" + brokerId + "/payments")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)), token)
                .andExpect(status().isOk());
    }

    @Test
    void brokerCrudLifecycle() throws Exception {
        Organization org = fixtures.organization("Broker Crud Org");
        User admin = fixtures.user(org.getId(), "BC Admin", "ORGANIZATION_ADMIN");
        String token = loginToken(admin.getUsername(), fixtures.password());

        long brokerId = createBroker(token, "Crud Broker");
        getAuthed(token, "/api/v1/brokers/" + brokerId)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.name").value("Crud Broker"))
                .andExpect(jsonPath("$.data.status").value("ACTIVE"));

        getAuthed(token, "/api/v1/brokers?search=Crud")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(1));

        Map<String, Object> update = new LinkedHashMap<>();
        update.put("name", "Crud Broker Updated");
        update.put("phone", "0171111111");
        update.put("address", "New House");
        update.put("status", "INACTIVE");
        update.put("notes", "changed");
        performAuthed(put("/api/v1/brokers/" + brokerId)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(update)), token)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.name").value("Crud Broker Updated"))
                .andExpect(jsonPath("$.data.status").value("INACTIVE"));

        performAuthed(delete("/api/v1/brokers/" + brokerId), token)
                .andExpect(status().isOk());
        getAuthed(token, "/api/v1/brokers/" + brokerId)
                .andExpect(status().isNotFound());
    }

    @Test
    void brokerTenantIsolation() throws Exception {
        Organization orgA = fixtures.organization("Broker Tenant A");
        Organization orgB = fixtures.organization("Broker Tenant B");
        User adminA = fixtures.user(orgA.getId(), "BTA Admin", "ORGANIZATION_ADMIN");
        User adminB = fixtures.user(orgB.getId(), "BTB Admin", "ORGANIZATION_ADMIN");
        String tokenA = loginToken(adminA.getUsername(), fixtures.password());
        String tokenB = loginToken(adminB.getUsername(), fixtures.password());

        long brokerId = createBroker(tokenA, "Tenant A Broker");
        createBroker(tokenB, "Tenant B Broker");

        getAuthed(tokenB, "/api/v1/brokers/" + brokerId)
                .andExpect(status().isNotFound());
        getAuthed(tokenB, "/api/v1/brokers")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(1))
                .andExpect(jsonPath("$.data.content[0].name").value("Tenant B Broker"));
    }

    @Test
    void dealerSellsLotToBrokerAndBrokerLedgerDebitIsCreated() throws Exception {
        Organization org = fixtures.organization("Sell Lot Org");
        Dealer dealer = fixtures.dealer(org.getId(), "Sell Dealer");
        Farmer farmer = fixtures.farmer(org.getId(), dealer.getId(), "Sell Farmer");
        User admin = fixtures.user(org.getId(), "Sell Admin", "ORGANIZATION_ADMIN");
        String token = loginToken(admin.getUsername(), fixtures.password());
        long batchId = createBatch(token, farmer.getId());
        long lotId = createSaleLot(token, batchId, "1", "15.00", "32.50", "120.00");
        long brokerId = createBroker(token, "Sell Broker");

        Map<String, Object> item = new LinkedHashMap<>();
        item.put("saleLotId", lotId);
        item.put("sellingPrice", "150.00");
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("saleDate", LocalDate.now().toString());
        body.put("items", List.of(item));
        performAuthed(post("/api/v1/brokers/" + brokerId + "/sales")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)), token)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].amount").value(4875.00))
                .andExpect(jsonPath("$.data[0].serialNumber").value("1"))
                .andExpect(jsonPath("$.data[0].farmerUnitPrice").value(120.00))
                .andExpect(jsonPath("$.data[0].sellingPrice").value(150.00));

        SaleLot lot = saleLotRepository.findByOrganizationIdAndId(org.getId(), lotId).orElseThrow();
        assertThat(lot.getStatus()).isEqualTo(SaleLotStatus.SOLD);

        List<BrokerSale> sales = brokerSaleRepository.findAll();
        assertThat(sales).hasSize(1);
        assertThat(sales.get(0).getAmount()).isEqualByComparingTo("4875.00");

        List<BrokerLedgerEntry> entries = brokerLedgerEntryRepository.findAll();
        assertThat(entries).hasSize(1);
        assertThat(entries.get(0).getEntryType().name()).isEqualTo("DEBIT");
        assertThat(entries.get(0).getAmount()).isEqualByComparingTo("4875.00");

        getAuthed(token, "/api/v1/brokers/" + brokerId + "/outstanding")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.outstandingAmount").value(4875.00));

        getAuthed(token, "/api/v1/sale-lots/" + lotId)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("SOLD"))
                .andExpect(jsonPath("$.data.brokerName").value("Sell Broker"));
    }

    @Test
    void multipleLotsToSameBrokerAndDifferentBrokers() throws Exception {
        Organization org = fixtures.organization("Multi Broker Org");
        Dealer dealer = fixtures.dealer(org.getId(), "MB Dealer");
        Farmer farmer = fixtures.farmer(org.getId(), dealer.getId(), "MB Farmer");
        User admin = fixtures.user(org.getId(), "MB Admin", "ORGANIZATION_ADMIN");
        String token = loginToken(admin.getUsername(), fixtures.password());
        long batchId = createBatch(token, farmer.getId());
        long lot1 = createSaleLot(token, batchId, "1", "15.00", "32.50", "120.00");
        long lot2 = createSaleLot(token, batchId, "2", "15.00", "31.80", "120.00");
        long lot3 = createSaleLot(token, batchId, "3", "10.00", "21.40", "120.00");
        long brokerA = createBroker(token, "Broker A");
        long brokerB = createBroker(token, "Broker B");

        Map<String, Object> item1 = new LinkedHashMap<>();
        item1.put("saleLotId", lot1);
        item1.put("sellingPrice", "150.00");
        Map<String, Object> item2 = new LinkedHashMap<>();
        item2.put("saleLotId", lot2);
        item2.put("sellingPrice", "150.00");
        Map<String, Object> item3 = new LinkedHashMap<>();
        item3.put("saleLotId", lot3);
        item3.put("sellingPrice", "155.00");
        Map<String, Object> toA = new LinkedHashMap<>();
        toA.put("saleDate", LocalDate.now().toString());
        toA.put("items", List.of(item1, item2));
        Map<String, Object> toB = new LinkedHashMap<>();
        toB.put("saleDate", LocalDate.now().toString());
        toB.put("items", List.of(item3));

        performAuthed(post("/api/v1/brokers/" + brokerA + "/sales")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(toA)), token)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(2));
        performAuthed(post("/api/v1/brokers/" + brokerB + "/sales")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(toB)), token)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1));

        getAuthed(token, "/api/v1/brokers/" + brokerA + "/purchases")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(2));
        getAuthed(token, "/api/v1/brokers/" + brokerB + "/purchases")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(1));

        assertThat(brokerSaleRepository.findAll()).hasSize(3);
        assertThat(brokerLedgerEntryRepository.findAll()).hasSize(3);
    }

    @Test
    void soldLotCannotBeSoldAgain() throws Exception {
        Organization org = fixtures.organization("Double Sell Org");
        Dealer dealer = fixtures.dealer(org.getId(), "DBS Dealer");
        Farmer farmer = fixtures.farmer(org.getId(), dealer.getId(), "DBS Farmer");
        User admin = fixtures.user(org.getId(), "DBS Admin", "ORGANIZATION_ADMIN");
        String token = loginToken(admin.getUsername(), fixtures.password());
        long batchId = createBatch(token, farmer.getId());
        long lotId = createSaleLot(token, batchId, "1", "15.00", "32.50", "120.00");
        long brokerA = createBroker(token, "Double Broker A");
        long brokerB = createBroker(token, "Double Broker B");

        sellLot(token, brokerA, lotId, "150.00");

        Map<String, Object> item = new LinkedHashMap<>();
        item.put("saleLotId", lotId);
        item.put("sellingPrice", "160.00");
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("saleDate", LocalDate.now().toString());
        body.put("items", List.of(item));
        performAuthed(post("/api/v1/brokers/" + brokerB + "/sales")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)), token)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BUSINESS_ERROR"));

        assertThat(brokerSaleRepository.findAll()).hasSize(1);
        assertThat(brokerLedgerEntryRepository.findAll()).hasSize(1);
    }

    @Test
    void purchaseHistoryIncludesSerialPiecesWeightAndPrices() throws Exception {
        Organization org = fixtures.organization("History Org");
        Dealer dealer = fixtures.dealer(org.getId(), "Hist Dealer");
        Farmer farmer = fixtures.farmer(org.getId(), dealer.getId(), "Hist Farmer");
        User admin = fixtures.user(org.getId(), "Hist Admin", "ORGANIZATION_ADMIN");
        String token = loginToken(admin.getUsername(), fixtures.password());
        long batchId = createBatch(token, farmer.getId());
        long lotId = createSaleLot(token, batchId, "7", "15.00", "32.50", "120.00");
        long brokerId = createBroker(token, "History Broker");
        sellLot(token, brokerId, lotId, "150.00");

        getAuthed(token, "/api/v1/brokers/" + brokerId + "/purchases")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(1))
                .andExpect(jsonPath("$.data.content[0].serialNumber").value("7"))
                .andExpect(jsonPath("$.data.content[0].pieces").value(15.00))
                .andExpect(jsonPath("$.data.content[0].weight").value(32.50))
                .andExpect(jsonPath("$.data.content[0].farmerUnitPrice").value(120.00))
                .andExpect(jsonPath("$.data.content[0].sellingPrice").value(150.00))
                .andExpect(jsonPath("$.data.content[0].amount").value(4875.00))
                .andExpect(jsonPath("$.data.content[0].farmerName").value("Hist Farmer"));
    }

    @Test
    void brokerPaymentCreatesCreditAndReducesOutstanding() throws Exception {
        Organization org = fixtures.organization("Broker Pay Org");
        Dealer dealer = fixtures.dealer(org.getId(), "BP Dealer");
        Farmer farmer = fixtures.farmer(org.getId(), dealer.getId(), "BP Farmer");
        User admin = fixtures.user(org.getId(), "BP Admin", "ORGANIZATION_ADMIN");
        String token = loginToken(admin.getUsername(), fixtures.password());
        long batchId = createBatch(token, farmer.getId());
        long lotId = createSaleLot(token, batchId, "1", "15.00", "32.50", "120.00");
        long brokerId = createBroker(token, "Pay Broker");
        sellLot(token, brokerId, lotId, "150.00");

        getAuthed(token, "/api/v1/brokers/" + brokerId + "/outstanding")
                .andExpect(jsonPath("$.data.outstandingAmount").value(4875.00));

        createBrokerPayment(token, brokerId, dealer.getId(), "2000.00", "CASH", null);

        getAuthed(token, "/api/v1/brokers/" + brokerId + "/ledger")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(2))
                .andExpect(jsonPath("$.data.content[0].entryType").value("CREDIT"))
                .andExpect(jsonPath("$.data.content[0].amount").value(2000.00));

        getAuthed(token, "/api/v1/brokers/" + brokerId + "/outstanding")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.outstandingAmount").value(2875.00));

        getAuthed(token, "/api/v1/brokers/" + brokerId + "/payments")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(1));
    }

    @Test
    void bankPaymentRequiresReferenceNumber() throws Exception {
        Organization org = fixtures.organization("Bank Pay Org");
        Dealer dealer = fixtures.dealer(org.getId(), "BKP Dealer");
        Farmer farmer = fixtures.farmer(org.getId(), dealer.getId(), "BKP Farmer");
        User admin = fixtures.user(org.getId(), "BKP Admin", "ORGANIZATION_ADMIN");
        String token = loginToken(admin.getUsername(), fixtures.password());
        long brokerId = createBroker(token, "Bank Broker");

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("dealerId", dealer.getId());
        body.put("amount", "1000.00");
        body.put("paymentMethod", "BANK");
        body.put("paymentDate", LocalDate.now().toString());
        performAuthed(post("/api/v1/brokers/" + brokerId + "/payments")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)), token)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_PAYMENT"));
        assertThat(brokerLedgerEntryRepository.findAll()).isEmpty();
    }

    @Test
    void failedBrokerSaleCreatesNoDebit() throws Exception {
        Organization org = fixtures.organization("Failed Sale Org");
        Dealer dealer = fixtures.dealer(org.getId(), "FBS Dealer");
        Farmer farmer = fixtures.farmer(org.getId(), dealer.getId(), "FBS Farmer");
        User admin = fixtures.user(org.getId(), "FBS Admin", "ORGANIZATION_ADMIN");
        String token = loginToken(admin.getUsername(), fixtures.password());
        long batchId = createBatch(token, farmer.getId());
        long lotId = createSaleLot(token, batchId, "1", "15.00", "32.50", "120.00");
        long brokerId = createBroker(token, "Failed Broker");

        Map<String, Object> item = new LinkedHashMap<>();
        item.put("saleLotId", lotId);
        item.put("sellingPrice", "-5.00");
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("saleDate", LocalDate.now().toString());
        body.put("items", List.of(item));
        performAuthed(post("/api/v1/brokers/" + brokerId + "/sales")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)), token)
                .andExpect(status().isBadRequest());

        SaleLot lot = saleLotRepository.findByOrganizationIdAndId(org.getId(), lotId).orElseThrow();
        assertThat(lot.getStatus()).isEqualTo(SaleLotStatus.AVAILABLE);
        assertThat(brokerSaleRepository.findAll()).isEmpty();
        assertThat(brokerLedgerEntryRepository.findAll()).isEmpty();
    }

    @Test
    void deleteBrokerWithHistoryIsRejected() throws Exception {
        Organization org = fixtures.organization("Del Hist Org");
        Dealer dealer = fixtures.dealer(org.getId(), "DH Dealer");
        Farmer farmer = fixtures.farmer(org.getId(), dealer.getId(), "DH Farmer");
        User admin = fixtures.user(org.getId(), "DH Admin", "ORGANIZATION_ADMIN");
        String token = loginToken(admin.getUsername(), fixtures.password());
        long batchId = createBatch(token, farmer.getId());
        long lotId = createSaleLot(token, batchId, "1", "15.00", "32.50", "120.00");
        long brokerId = createBroker(token, "Hist Broker");
        sellLot(token, brokerId, lotId, "150.00");

        performAuthed(delete("/api/v1/brokers/" + brokerId), token)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BUSINESS_ERROR"));
        assertThat(brokerRepository.findById(brokerId)).isPresent();
    }
}
