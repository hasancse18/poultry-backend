package com.poultrysaas.common;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.poultrysaas.common.security.UserPrincipal;
import com.poultrysaas.dealer.entity.Dealer;
import com.poultrysaas.farmer.entity.Farmer;
import com.poultrysaas.organization.entity.Organization;
import com.poultrysaas.organization.repository.OrganizationRepository;
import com.poultrysaas.product.entity.Product;
import com.poultrysaas.productcategory.entity.ProductCategory;
import com.poultrysaas.reversal.repository.TransactionReversalRepository;
import com.poultrysaas.user.entity.User;
import com.poultrysaas.voucher.service.VoucherService;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Non-transactional concurrency test: each worker thread reverses the same
 * posted voucher in its own transaction. Exactly one must succeed; the DB
 * unique index on transaction_reversals(document_type, original_document_id)
 * plus the pessimistic row lock prevent double reversal.
 */
@SpringBootTest
@AutoConfigureMockMvc
class ReversalConcurrencyIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private TestDataFactory fixtures;

    @Autowired
    private VoucherService voucherService;

    @Autowired
    private TransactionReversalRepository reversalRepository;

    @Autowired
    private OrganizationRepository organizationRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private Organization org;
    private Dealer dealer;
    private Farmer farmer;
    private ProductCategory category;
    private Product product;
    private User admin;
    private long voucherId;

    private void setUpAndPostVoucher() throws Exception {
        org = fixtures.organization("Conc Rev Org");
        dealer = fixtures.dealer(org.getId(), "Conc Dealer");
        farmer = fixtures.farmer(org.getId(), dealer.getId(), "Conc Farmer");
        category = fixtures.category(org.getId(), "Conc Cat", "VCH-CN");
        product = fixtures.product(org.getId(), category.getId(), "Conc Feed", "VCH-CF");
        admin = fixtures.user(org.getId(), "Conc Admin", "ORGANIZATION_ADMIN");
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

        Map<String, Object> item = new LinkedHashMap<>();
        item.put("productId", product.getId());
        item.put("quantity", "5.00");
        item.put("unitPrice", "3.00");
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("dealerId", dealer.getId());
        body.put("farmerId", farmer.getId());
        body.put("voucherDate", LocalDate.now().toString());
        body.put("discount", "0");
        body.put("items", List.of(item));
        String createResponse = performAuthed(post("/api/v1/vouchers")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)), token)
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        voucherId = objectMapper.readTree(createResponse).path("data").path("id").asLong();
        performAuthed(post("/api/v1/vouchers/" + voucherId + "/confirm"), token)
                .andExpect(status().isOk());
        performAuthed(post("/api/v1/vouchers/" + voucherId + "/post"), token)
                .andExpect(status().isOk());
    }

    private String loginToken(String username, String password) throws Exception {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("username", username);
        body.put("password", password);
        String response = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).path("data").path("accessToken").asText();
    }

    private org.springframework.test.web.servlet.ResultActions performAuthed(
            org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder builder, String token)
            throws Exception {
        return mockMvc.perform(builder.header(HttpHeaders.AUTHORIZATION, "Bearer " + token));
    }

    @BeforeEach
    void wipeLeftoverOrgs() {
        List<Long> ids = organizationRepository.findAll().stream()
                .filter(o -> o.getName() != null && o.getName().equals("Conc Rev Org"))
                .map(Organization::getId)
                .toList();
        for (Long id : ids) {
            deleteOrg(id);
        }
    }

    @AfterEach
    void cleanup() {
        if (org != null) {
            deleteOrg(org.getId());
        }
    }

    private void deleteOrg(Long oid) {
        String[] tables = {
                "transaction_reversals",
                "return_request_items", "return_requests",
                "broker_ledger_entries", "broker_payments", "broker_sales", "brokers",
                "sale_lots", "daily_batch_records", "farmer_batches",
                "payments", "ledger_entries", "voucher_items",
                "inventory_transactions", "inventory", "vouchers", "document_sequences",
                "users", "farmers", "dealers", "products", "product_categories"
        };
        for (String table : tables) {
            jdbcTemplate.update("DELETE FROM " + table + " WHERE organization_id = ?", oid);
        }
        organizationRepository.deleteById(oid);
    }

    @Test
    void concurrentReversalsOnlyOneSucceeds() throws Exception {
        setUpAndPostVoucher();

        UserPrincipal principal = UserPrincipal.builder()
                .id(admin.getId())
                .username(admin.getUsername())
                .fullName(admin.getFullName())
                .organizationId(org.getId())
                .dealerId(null)
                .farmerId(null)
                .enabled(true)
                .roles(Set.of("ORGANIZATION_ADMIN"))
                .build();

        CountDownLatch start = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(4);
        AtomicInteger successes = new AtomicInteger();
        AtomicInteger rejected = new AtomicInteger();
        Callable<Void> reversal = () -> {
            start.await();
            var authentication = new UsernamePasswordAuthenticationToken(
                    principal, null, principal.getAuthorities());
            SecurityContextHolder.getContext().setAuthentication(authentication);
            try {
                voucherService.reverse(voucherId, "concurrent");
                successes.incrementAndGet();
            } catch (RuntimeException expected) {
                rejected.incrementAndGet();
            } finally {
                SecurityContextHolder.clearContext();
            }
            return null;
        };

        try {
            List<Future<Void>> futures = List.of(
                    pool.submit(reversal),
                    pool.submit(reversal),
                    pool.submit(reversal),
                    pool.submit(reversal));
            start.countDown();
            for (Future<Void> future : futures) {
                future.get();
            }
            assertThat(successes.get()).isEqualTo(1);
            assertThat(rejected.get()).isEqualTo(3);
            assertThat(reversalRepository
                    .findByDocumentTypeAndOriginalDocumentId(
                            com.poultrysaas.reversal.entity.ReversalDocumentType.VOUCHER, voucherId))
                    .isPresent();
        } finally {
            pool.shutdownNow();
        }
    }
}
