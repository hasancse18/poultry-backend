package com.poultrysaas.organization;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.poultrysaas.broker.repository.BrokerLedgerEntryRepository;
import com.poultrysaas.broker.repository.BrokerRepository;
import com.poultrysaas.broker.repository.BrokerSaleRepository;
import com.poultrysaas.common.AbstractIntegrationTest;
import com.poultrysaas.dealer.entity.Dealer;
import com.poultrysaas.farmer.entity.Farmer;
import com.poultrysaas.organization.entity.Organization;
import com.poultrysaas.organization.entity.OrganizationType;
import com.poultrysaas.payment.repository.PaymentRepository;
import com.poultrysaas.returns.repository.ReturnRequestRepository;
import com.poultrysaas.salelot.repository.SaleLotRepository;
import com.poultrysaas.user.entity.User;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;

/**
 * Phase 5B parity: an independent DEALER-type organization must exercise the
 * same dealer-business workflows (poultry sale lots, brokers, dealer→broker
 * sales, broker payments, farmer payments, returns) through the same APIs as a
 * POULTRY_COMPANY organization.
 */
class IndependentDealerPhase5BParityTest extends AbstractIntegrationTest {

    @Autowired
    private SaleLotRepository saleLotRepository;

    @Autowired
    private BrokerRepository brokerRepository;

    @Autowired
    private BrokerSaleRepository brokerSaleRepository;

    @Autowired
    private BrokerLedgerEntryRepository brokerLedgerEntryRepository;

    @Autowired
    private PaymentRepository paymentRepository;

    @Autowired
    private ReturnRequestRepository returnRequestRepository;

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

    private long createSaleLot(String token, long batchId, String serial) throws Exception {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("batchId", batchId);
        body.put("serialNumber", serial);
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

    private long createBroker(String token, String name) throws Exception {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("name", name);
        body.put("phone", "0172222222");
        body.put("address", "Ind Broker House");
        String response = performAuthed(post("/api/v1/brokers")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)), token)
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).path("data").path("id").asLong();
    }

    @Test
    void independentDealerOrgRunsFullPhase5BWorkflow() throws Exception {
        Organization org = fixtures.organization("Ind Dealer Phase5B", OrganizationType.DEALER);
        Dealer profile = fixtures.dealer(org.getId(), "Ind Profile");
        Farmer farmer = fixtures.farmer(org.getId(), profile.getId(), "Ind Farmer");
        User admin = fixtures.user(org.getId(), "Ind Admin", "ORGANIZATION_ADMIN");
        String token = loginToken(admin.getUsername(), fixtures.password());
        com.poultrysaas.productcategory.entity.ProductCategory category =
                fixtures.category(org.getId(), "Feed", "FEED");
        com.poultrysaas.product.entity.Product product =
                fixtures.product(org.getId(), category.getId(), "Ind Feed", "IND-FEED");

        long batchId = createBatch(token, farmer.getId());
        long lotId = createSaleLot(token, batchId, "1");
        getAuthed(token, "/api/v1/sale-lots/" + lotId)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("AVAILABLE"));

        long brokerId = createBroker(token, "Ind Broker");

        Map<String, Object> item = new LinkedHashMap<>();
        item.put("saleLotId", lotId);
        item.put("sellingPrice", "150.00");
        Map<String, Object> sale = new LinkedHashMap<>();
        sale.put("saleDate", LocalDate.now().toString());
        sale.put("items", List.of(item));
        performAuthed(post("/api/v1/brokers/" + brokerId + "/sales")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(sale)), token)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].amount").value(4875.00));

        getAuthed(token, "/api/v1/brokers/" + brokerId + "/outstanding")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.outstandingAmount").value(4875.00));

        Map<String, Object> payment = new LinkedHashMap<>();
        payment.put("dealerId", profile.getId());
        payment.put("amount", "2000.00");
        payment.put("paymentMethod", "CASH");
        payment.put("paymentDate", LocalDate.now().toString());
        performAuthed(post("/api/v1/brokers/" + brokerId + "/payments")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(payment)), token)
                .andExpect(status().isOk());
        getAuthed(token, "/api/v1/brokers/" + brokerId + "/outstanding")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.outstandingAmount").value(2875.00));

        Map<String, Object> farmerPayment = new LinkedHashMap<>();
        farmerPayment.put("dealerId", profile.getId());
        farmerPayment.put("amount", "1000.00");
        farmerPayment.put("paymentMethod", "CASH");
        farmerPayment.put("paymentDate", LocalDate.now().toString());
        performAuthed(post("/api/v1/farmers/" + farmer.getId() + "/payments")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(farmerPayment)), token)
                .andExpect(status().isOk());

        assertDoesNotThrow(() -> {
            Map<String, Object> returnItem = new LinkedHashMap<>();
            returnItem.put("productId", product.getId());
            returnItem.put("quantity", "1.00");
            returnItem.put("unitPrice", "100.00");
            Map<String, Object> returnBody = new LinkedHashMap<>();
            returnBody.put("farmerId", farmer.getId());
            returnBody.put("returnDate", LocalDate.now().toString());
            returnBody.put("items", List.of(returnItem));
            return performAuthed(post("/api/v1/returns")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(returnBody)), token);
        });

        assertThat(saleLotRepository.findAll()).hasSize(1);
        assertThat(brokerRepository.findAll()).hasSize(1);
        assertThat(brokerSaleRepository.findAll()).hasSize(1);
        assertThat(brokerLedgerEntryRepository.findAll()).hasSize(2);
        assertThat(paymentRepository.findAll()).hasSize(1);
        assertThat(returnRequestRepository.findAll()).hasSize(1);
    }

    @Test
    void dealerScopedUserCanManageOwnBrokerWorkflow() throws Exception {
        Organization org = fixtures.organization("Ind Dealer Scoped", OrganizationType.DEALER);
        Dealer profile = fixtures.dealer(org.getId(), "Ind Profile Scoped");
        Farmer farmer = fixtures.farmer(org.getId(), profile.getId(), "Ind Scoped Farmer");
        User dealerUser = fixtures.dealerUser(org.getId(), profile.getId(), "Ind Dealer User");
        String token = loginToken(dealerUser.getUsername(), fixtures.password());

        long batchId = createBatch(token, farmer.getId());
        long lotId = createSaleLot(token, batchId, "1");
        long brokerId = createBroker(token, "Scoped Broker");

        Map<String, Object> item = new LinkedHashMap<>();
        item.put("saleLotId", lotId);
        item.put("sellingPrice", "150.00");
        Map<String, Object> sale = new LinkedHashMap<>();
        sale.put("saleDate", LocalDate.now().toString());
        sale.put("items", List.of(item));
        performAuthed(post("/api/v1/brokers/" + brokerId + "/sales")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(sale)), token)
                .andExpect(status().isOk());

        getAuthed(token, "/api/v1/brokers")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(1));
        getAuthed(token, "/api/v1/brokers/" + brokerId + "/outstanding")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.outstandingAmount").value(4875.00));
        assertThat(brokerSaleRepository.findAll()).hasSize(1);
        assertThat(brokerLedgerEntryRepository.findAll()).hasSize(1);
    }
}
