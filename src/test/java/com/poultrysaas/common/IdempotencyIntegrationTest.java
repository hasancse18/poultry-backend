package com.poultrysaas.common;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.poultrysaas.dealer.entity.Dealer;
import com.poultrysaas.farmer.entity.Farmer;
import com.poultrysaas.inventory.repository.InventoryRepository;
import com.poultrysaas.ledger.repository.LedgerEntryRepository;
import com.poultrysaas.organization.entity.Organization;
import com.poultrysaas.payment.repository.PaymentRepository;
import com.poultrysaas.product.entity.Product;
import com.poultrysaas.productcategory.entity.ProductCategory;
import com.poultrysaas.user.entity.User;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;

class IdempotencyIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private PaymentRepository paymentRepository;

    @Autowired
    private LedgerEntryRepository ledgerEntryRepository;

    @Autowired
    private InventoryRepository inventoryRepository;

    @Test
    void duplicateVoucherCreateWithSameIdempotencyKeyReturnsSameDocument() throws Exception {
        Organization org = fixtures.organization("Idem Org");
        Dealer dealer = fixtures.dealer(org.getId(), "Idem Dealer");
        Farmer farmer = fixtures.farmer(org.getId(), dealer.getId(), "Idem Farmer");
        ProductCategory category = fixtures.category(org.getId(), "Idem Cat", "VCH-IDM");
        Product product = fixtures.product(org.getId(), category.getId(), "Idem Feed", "VCH-ID");
        User admin = fixtures.user(org.getId(), "Idem Admin", "ORGANIZATION_ADMIN");
        String token = loginToken(admin.getUsername(), fixtures.password());

        Map<String, Object> item = new LinkedHashMap<>();
        item.put("productId", product.getId());
        item.put("quantity", "10.00");
        item.put("unitPrice", "5.00");
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("dealerId", dealer.getId());
        body.put("farmerId", farmer.getId());
        body.put("voucherDate", LocalDate.now().toString());
        body.put("discount", "0");
        body.put("items", List.of(item));

        String first = performAuthed(post("/api/v1/vouchers")
                .header("Idempotency-Key", "idem-voucher-1")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)), token)
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        String second = performAuthed(post("/api/v1/vouchers")
                .header("Idempotency-Key", "idem-voucher-1")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)), token)
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        long firstId = objectMapper.readTree(first).path("data").path("id").asLong();
        long secondId = objectMapper.readTree(second).path("data").path("id").asLong();
        assertThat(secondId).isEqualTo(firstId);
    }

    @Test
    void duplicateVoucherCreatePostsLedgerOnceOnly() throws Exception {
        Organization org = fixtures.organization("Idem2 Org");
        Dealer dealer = fixtures.dealer(org.getId(), "Idem2 Dealer");
        Farmer farmer = fixtures.farmer(org.getId(), dealer.getId(), "Idem2 Farmer");
        ProductCategory category = fixtures.category(org.getId(), "Idem2 Cat", "VCH-I2");
        Product product = fixtures.product(org.getId(), category.getId(), "Idem2 Feed", "VCH-I2F");
        User admin = fixtures.user(org.getId(), "Idem2 Admin", "ORGANIZATION_ADMIN");
        String token = loginToken(admin.getUsername(), fixtures.password());

        Map<String, Object> item = new LinkedHashMap<>();
        item.put("productId", product.getId());
        item.put("quantity", "3.00");
        item.put("unitPrice", "2.00");
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("dealerId", dealer.getId());
        body.put("farmerId", farmer.getId());
        body.put("voucherDate", LocalDate.now().toString());
        body.put("discount", "0");
        body.put("items", List.of(item));

        performAuthed(post("/api/v1/vouchers")
                .header("Idempotency-Key", "idem-voucher-2")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)), token)
                .andExpect(status().isOk());
        performAuthed(post("/api/v1/vouchers")
                .header("Idempotency-Key", "idem-voucher-2")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)), token)
                .andExpect(status().isOk());

        assertThat(inventoryRepository.findAll().stream()
                .filter(i -> i.getProductId().equals(product.getId()))
                .findFirst().isEmpty()).isTrue();
        assertThat(ledgerEntryRepository.findAll()).isEmpty();
    }

    @Test
    void duplicatePaymentWithSameIdempotencyKeyReturnsSameDocument() throws Exception {
        Organization org = fixtures.organization("IdemPay Org");
        Dealer dealer = fixtures.dealer(org.getId(), "IdemPay Dealer");
        Farmer farmer = fixtures.farmer(org.getId(), dealer.getId(), "IdemPay Farmer");
        User admin = fixtures.user(org.getId(), "IdemPay Admin", "ORGANIZATION_ADMIN");
        String token = loginToken(admin.getUsername(), fixtures.password());

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("dealerId", dealer.getId());
        body.put("amount", "750.00");
        body.put("paymentMethod", "CASH");
        body.put("paymentDate", LocalDate.now().toString());

        String first = performAuthed(post("/api/v1/farmers/" + farmer.getId() + "/payments")
                .header("Idempotency-Key", "idem-pay-1")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)), token)
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        String second = performAuthed(post("/api/v1/farmers/" + farmer.getId() + "/payments")
                .header("Idempotency-Key", "idem-pay-1")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)), token)
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        long firstId = objectMapper.readTree(first).path("data").path("id").asLong();
        long secondId = objectMapper.readTree(second).path("data").path("id").asLong();
        assertThat(secondId).isEqualTo(firstId);
        assertThat(paymentRepository.findAll()).hasSize(1);
        assertThat(ledgerEntryRepository.findAll()).hasSize(1);
    }

    @Test
    void differentIdempotencyKeysCreateSeparateDocuments() throws Exception {
        Organization org = fixtures.organization("Idem3 Org");
        Dealer dealer = fixtures.dealer(org.getId(), "Idem3 Dealer");
        Farmer farmer = fixtures.farmer(org.getId(), dealer.getId(), "Idem3 Farmer");
        User admin = fixtures.user(org.getId(), "Idem3 Admin", "ORGANIZATION_ADMIN");
        String token = loginToken(admin.getUsername(), fixtures.password());

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("dealerId", dealer.getId());
        body.put("amount", "60.00");
        body.put("paymentMethod", "CASH");
        body.put("paymentDate", LocalDate.now().toString());

        performAuthed(post("/api/v1/farmers/" + farmer.getId() + "/payments")
                .header("Idempotency-Key", "idem-pay-a")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)), token)
                .andExpect(status().isOk());
        performAuthed(post("/api/v1/farmers/" + farmer.getId() + "/payments")
                .header("Idempotency-Key", "idem-pay-b")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)), token)
                .andExpect(status().isOk());

        assertThat(paymentRepository.findAll()).hasSize(2);
        assertThat(ledgerEntryRepository.findAll()).hasSize(2);
    }
}
