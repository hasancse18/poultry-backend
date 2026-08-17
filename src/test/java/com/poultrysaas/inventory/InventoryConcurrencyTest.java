package com.poultrysaas.inventory;

import static org.assertj.core.api.Assertions.assertThat;

import com.poultrysaas.common.TestDataFactory;
import com.poultrysaas.common.entity.Status;
import com.poultrysaas.common.exception.BusinessException;
import com.poultrysaas.common.exception.InsufficientStockException;
import com.poultrysaas.common.security.UserPrincipal;
import com.poultrysaas.dealer.entity.Dealer;
import com.poultrysaas.dealer.repository.DealerRepository;
import com.poultrysaas.inventory.dto.AdjustmentRequest;
import com.poultrysaas.inventory.dto.PurchaseRequest;
import com.poultrysaas.inventory.dto.TransferRequest;
import com.poultrysaas.inventory.entity.Inventory;
import com.poultrysaas.inventory.entity.StockPoint;
import com.poultrysaas.inventory.repository.InventoryRepository;
import com.poultrysaas.inventory.repository.InventoryTransactionRepository;
import com.poultrysaas.inventory.service.InventoryService;
import com.poultrysaas.organization.entity.Organization;
import com.poultrysaas.organization.repository.OrganizationRepository;
import com.poultrysaas.product.entity.Product;
import com.poultrysaas.product.repository.ProductRepository;
import com.poultrysaas.productcategory.entity.ProductCategory;
import com.poultrysaas.productcategory.repository.ProductCategoryRepository;
import com.poultrysaas.user.entity.Role;
import com.poultrysaas.user.entity.User;
import com.poultrysaas.user.repository.UserRepository;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

@SpringBootTest
class InventoryConcurrencyTest {

    @Autowired
    private InventoryService inventoryService;

    @Autowired
    private InventoryRepository inventoryRepository;

    @Autowired
    private InventoryTransactionRepository transactionRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private DealerRepository dealerRepository;

    @Autowired
    private ProductCategoryRepository productCategoryRepository;

    @Autowired
    private OrganizationRepository organizationRepository;

    @Autowired
    private TestDataFactory fixtures;

    private final List<Organization> createdOrgs = new ArrayList<>();

    @AfterEach
    void cleanup() {
        SecurityContextHolder.clearContext();
        for (Organization org : createdOrgs) {
            Long orgId = org.getId();
            transactionRepository.deleteAll(transactionRepository.findAll().stream()
                    .filter(t -> orgId.equals(t.getOrganizationId())).toList());
            inventoryRepository.deleteAll(inventoryRepository.findAll().stream()
                    .filter(i -> orgId.equals(i.getOrganizationId())).toList());
            userRepository.deleteAll(userRepository.findAll().stream()
                    .filter(u -> orgId.equals(u.getOrganizationId())).toList());
            productRepository.deleteAll(productRepository.findAll().stream()
                    .filter(p -> orgId.equals(p.getOrganizationId())).toList());
            dealerRepository.deleteAll(dealerRepository.findAll().stream()
                    .filter(d -> orgId.equals(d.getOrganizationId())).toList());
            productCategoryRepository.deleteAll(productCategoryRepository.findAll().stream()
                    .filter(c -> orgId.equals(c.getOrganizationId())).toList());
            organizationRepository.delete(org);
        }
        createdOrgs.clear();
    }

    private Organization newOrg(String label) {
        Organization org = fixtures.organization(label);
        createdOrgs.add(org);
        return org;
    }

    private UserPrincipal principal(User user) {
        return UserPrincipal.builder()
                .id(user.getId())
                .username(user.getUsername())
                .fullName(user.getFullName())
                .organizationId(user.getOrganizationId())
                .dealerId(user.getDealerId())
                .farmerId(user.getFarmerId())
                .enabled(user.getStatus() == Status.ACTIVE)
                .roles(user.getRoles().stream().map(Role::getName).collect(Collectors.toSet()))
                .build();
    }

    private void setSecurity(User user) {
        UserPrincipal principal = principal(user);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities()));
    }

    private Inventory companyRow(Long organizationId, Long productId) {
        return inventoryRepository.findCompanyByOrganizationIdAndProductId(organizationId, productId).orElseThrow();
    }

    private Inventory dealerRow(Long organizationId, Long productId, Long dealerId) {
        return inventoryRepository.findDealerByOrganizationIdAndProductIdAndDealerId(
                organizationId, productId, dealerId).orElseThrow();
    }

    @Test
    void concurrentAdjustmentsNeverDriveStockNegative() throws Exception {
        Organization org = newOrg("Conc Alpha");
        ProductCategory category = fixtures.category(org.getId(), "Feed", "FEED");
        Product product = fixtures.product(org.getId(), category.getId(), "Conc Alpha Feed", "CONC-A1");
        User admin = fixtures.user(org.getId(), "Conc Admin A", "ORGANIZATION_ADMIN");

        setSecurity(admin);
        inventoryService.purchase(new PurchaseRequest(product.getId(), new BigDecimal("10"), null,
                StockPoint.COMPANY, null, "seed"));

        int threads = 8;
        BigDecimal decrement = new BigDecimal("3");
        ExecutorService executor = Executors.newFixedThreadPool(threads);
        CountDownLatch start = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(threads);
        AtomicInteger succeeded = new AtomicInteger();
        AtomicInteger insufficient = new AtomicInteger();
        for (int i = 0; i < threads; i++) {
            executor.submit(() -> {
                setSecurity(admin);
                try {
                    start.await();
                    try {
                        inventoryService.adjust(new AdjustmentRequest(product.getId(), decrement.negate(),
                                StockPoint.COMPANY, null, "concurrent", null));
                        succeeded.incrementAndGet();
                    } catch (InsufficientStockException ex) {
                        insufficient.incrementAndGet();
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } finally {
                    done.countDown();
                }
            });
        }
        start.countDown();
        assertThat(done.await(60, TimeUnit.SECONDS)).isTrue();
        executor.shutdownNow();

        assertThat(succeeded.get()).isEqualTo(3);
        assertThat(insufficient.get()).isEqualTo(5);
        assertThat(companyRow(org.getId(), product.getId()).getQuantity()).isEqualByComparingTo("1");
        assertThat(transactionRepository.countByOrganizationId(org.getId())).isEqualTo(4);
    }

    @Test
    void concurrentTransfersFromSingleSourceDoNotOverdraw() throws Exception {
        Organization org = newOrg("Conc Beta");
        ProductCategory category = fixtures.category(org.getId(), "Feed", "FEED");
        Product product = fixtures.product(org.getId(), category.getId(), "Conc Beta Feed", "CONC-B1");
        Dealer dealer = fixtures.dealer(org.getId(), "Conc Beta Dealer");
        User admin = fixtures.user(org.getId(), "Conc Admin B", "ORGANIZATION_ADMIN");

        setSecurity(admin);
        inventoryService.purchase(new PurchaseRequest(product.getId(), new BigDecimal("100"), null,
                StockPoint.COMPANY, null, "seed"));

        ExecutorService executor = Executors.newFixedThreadPool(2);
        CountDownLatch start = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(2);
        AtomicInteger succeeded = new AtomicInteger();
        AtomicInteger insufficient = new AtomicInteger();
        for (int i = 0; i < 2; i++) {
            executor.submit(() -> {
                setSecurity(admin);
                try {
                    start.await();
                    try {
                        inventoryService.transfer(new TransferRequest(product.getId(), new BigDecimal("60"),
                                StockPoint.COMPANY, null, StockPoint.DEALER, dealer.getId(), "concurrent"));
                        succeeded.incrementAndGet();
                    } catch (InsufficientStockException ex) {
                        insufficient.incrementAndGet();
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } finally {
                    done.countDown();
                }
            });
        }
        start.countDown();
        assertThat(done.await(60, TimeUnit.SECONDS)).isTrue();
        executor.shutdownNow();

        assertThat(succeeded.get()).isEqualTo(1);
        assertThat(insufficient.get()).isEqualTo(1);
        assertThat(companyRow(org.getId(), product.getId()).getQuantity()).isEqualByComparingTo("40");
        assertThat(dealerRow(org.getId(), product.getId(), dealer.getId()).getQuantity()).isEqualByComparingTo("60");
        assertThat(transactionRepository.countByOrganizationId(org.getId())).isEqualTo(3);
    }

    @Test
    void concurrentPurchasesCreateSingleCompanyRow() throws Exception {
        Organization org = newOrg("Conc Gamma");
        ProductCategory category = fixtures.category(org.getId(), "Feed", "FEED");
        Product product = fixtures.product(org.getId(), category.getId(), "Conc Gamma Feed", "CONC-C1");
        User admin = fixtures.user(org.getId(), "Conc Admin C", "ORGANIZATION_ADMIN");

        ExecutorService executor = Executors.newFixedThreadPool(2);
        CountDownLatch start = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(2);
        AtomicInteger succeeded = new AtomicInteger();
        for (int i = 0; i < 2; i++) {
            executor.submit(() -> {
                setSecurity(admin);
                try {
                    start.await();
                    inventoryService.purchase(new PurchaseRequest(product.getId(), new BigDecimal("50"), null,
                            StockPoint.COMPANY, null, "concurrent"));
                    succeeded.incrementAndGet();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (Exception e) {
                    throw new RuntimeException(e);
                } finally {
                    done.countDown();
                }
            });
        }
        start.countDown();
        assertThat(done.await(60, TimeUnit.SECONDS)).isTrue();
        executor.shutdownNow();

        assertThat(succeeded.get()).isEqualTo(2);
        long companyRows = inventoryRepository.findAll().stream()
                .filter(i -> i.getOrganizationId().equals(org.getId())
                        && i.getStockPoint() == StockPoint.COMPANY)
                .count();
        assertThat(companyRows).isEqualTo(1);
        assertThat(companyRow(org.getId(), product.getId()).getQuantity()).isEqualByComparingTo("100");
        assertThat(transactionRepository.countByOrganizationId(org.getId())).isEqualTo(2);
    }

    @Test
    void failedTransferRollsBackCompletely() {
        Organization org = newOrg("Conc Delta");
        ProductCategory category = fixtures.category(org.getId(), "Feed", "FEED");
        Product product = fixtures.product(org.getId(), category.getId(), "Conc Delta Feed", "CONC-D1");
        Dealer dealer = fixtures.dealer(org.getId(), "Conc Delta Dealer");
        User admin = fixtures.user(org.getId(), "Conc Admin D", "ORGANIZATION_ADMIN");

        setSecurity(admin);
        inventoryService.purchase(new PurchaseRequest(product.getId(), new BigDecimal("100"), null,
                StockPoint.COMPANY, null, "seed"));

        try {
            inventoryService.transfer(new TransferRequest(product.getId(), new BigDecimal("200"),
                    StockPoint.COMPANY, null, StockPoint.DEALER, dealer.getId(), "overdraw"));
        } catch (InsufficientStockException expected) {
            assertThat(expected.getCode()).isEqualTo("INSUFFICIENT_STOCK");
        }

        assertThat(companyRow(org.getId(), product.getId()).getQuantity()).isEqualByComparingTo("100");
        assertThat(inventoryRepository.findDealerByOrganizationIdAndProductIdAndDealerId(
                org.getId(), product.getId(), dealer.getId())).isEmpty();
        assertThat(transactionRepository.countByOrganizationId(org.getId())).isEqualTo(1);
        assertThat(transactionRepository.findAll().stream()
                .noneMatch(t -> t.getOrganizationId().equals(org.getId())
                        && t.getType() != null
                        && t.getType().name().startsWith("TRANSFER"))).isTrue();
    }

    @Test
    void failedPurchaseForForeignProductRollsBackCompletely() {
        Organization orgA = newOrg("Conc Epsilon");
        Organization orgB = newOrg("Conc Zeta");
        ProductCategory categoryB = fixtures.category(orgB.getId(), "Feed", "FEED");
        Product productB = fixtures.product(orgB.getId(), categoryB.getId(), "Conc Zeta Feed", "CONC-Z1");
        User adminA = fixtures.user(orgA.getId(), "Conc Admin E", "ORGANIZATION_ADMIN");

        setSecurity(adminA);
        try {
            inventoryService.purchase(new PurchaseRequest(productB.getId(), new BigDecimal("50"), null,
                    StockPoint.COMPANY, null, "foreign product"));
        } catch (BusinessException expected) {
            assertThat(expected.getCode()).isEqualTo("BUSINESS_ERROR");
        }

        assertThat(inventoryRepository.findAll().stream()
                .filter(i -> i.getOrganizationId().equals(orgA.getId()))
                .count()).isZero();
        assertThat(transactionRepository.countByOrganizationId(orgA.getId())).isZero();
    }
}
