package com.poultrysaas.inventory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.poultrysaas.common.AbstractIntegrationTest;
import com.poultrysaas.dealer.entity.Dealer;
import com.poultrysaas.inventory.entity.Inventory;
import com.poultrysaas.inventory.entity.InventoryTransactionType;
import com.poultrysaas.inventory.entity.StockPoint;
import com.poultrysaas.inventory.repository.InventoryRepository;
import com.poultrysaas.inventory.repository.InventoryTransactionRepository;
import com.poultrysaas.organization.entity.Organization;
import com.poultrysaas.product.entity.Product;
import com.poultrysaas.productcategory.entity.ProductCategory;
import com.poultrysaas.user.entity.User;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

class InventoryIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private InventoryRepository inventoryRepository;

    @Autowired
    private InventoryTransactionRepository transactionRepository;

    private ResultActions purchase(String token, Object body) throws Exception {
        return performAuthed(post("/api/v1/inventory/purchase")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)), token);
    }

    private ResultActions transfer(String token, Object body) throws Exception {
        return performAuthed(post("/api/v1/inventory/transfer")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)), token);
    }

    private ResultActions adjust(String token, Object body) throws Exception {
        return performAuthed(post("/api/v1/inventory/adjustment")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)), token);
    }

    private ResultActions returnStock(String token, Object body) throws Exception {
        return performAuthed(post("/api/v1/inventory/return")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)), token);
    }

    private Map<String, Object> purchaseBody(Long productId, String quantity) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("productId", productId);
        body.put("quantity", quantity);
        return body;
    }

    private Map<String, Object> purchaseBody(Long productId, String quantity, String stockPoint, Long dealerId) {
        Map<String, Object> body = purchaseBody(productId, quantity);
        body.put("stockPoint", stockPoint);
        body.put("dealerId", dealerId);
        return body;
    }

    private Map<String, Object> transferBody(Long productId, String quantity,
                                             String fromStockPoint, Long fromDealerId,
                                             String toStockPoint, Long toDealerId) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("productId", productId);
        body.put("quantity", quantity);
        body.put("fromStockPoint", fromStockPoint);
        body.put("fromDealerId", fromDealerId);
        body.put("toStockPoint", toStockPoint);
        body.put("toDealerId", toDealerId);
        return body;
    }

    private Inventory companyRow(Long organizationId, Long productId) {
        return inventoryRepository.findCompanyByOrganizationIdAndProductId(organizationId, productId).orElseThrow();
    }

    private Inventory dealerRow(Long organizationId, Long productId, Long dealerId) {
        return inventoryRepository.findDealerByOrganizationIdAndProductIdAndDealerId(
                organizationId, productId, dealerId).orElseThrow();
    }

    @Test
    void purchaseCreatesSingleCompanyRowAndRecordsBalanceAfter() throws Exception {
        Organization org = fixtures.organization("Inv Alpha");
        ProductCategory category = fixtures.category(org.getId(), "Feed", "FEED");
        Product product = fixtures.product(org.getId(), category.getId(), "Alpha Feed", "INV-A1");
        User admin = fixtures.user(org.getId(), "Inv Admin A", "ORGANIZATION_ADMIN");
        String token = loginToken(admin.getUsername(), fixtures.password());

        purchase(token, purchaseBody(product.getId(), "500.00"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.stockPoint").value("COMPANY"))
                .andExpect(jsonPath("$.data.dealerId").doesNotExist())
                .andExpect(jsonPath("$.data.quantity").value(500.00));

        purchase(token, purchaseBody(product.getId(), "500.00"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.quantity").value(1000.00));

        Inventory row = companyRow(org.getId(), product.getId());
        assertThat(row.getQuantity()).isEqualByComparingTo("1000.00");
        assertThat(inventoryRepository.findAll()).hasSizeGreaterThanOrEqualTo(1);

        String history = getAuthed(token, "/api/v1/inventory/transactions?productId=" + product.getId())
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertThat(objectMapper.readTree(history).path("data").path("totalElements").asInt()).isEqualTo(2);
        assertThat(objectMapper.readTree(history).path("data").path("content").get(0).path("balanceAfter").asDouble())
                .isEqualTo(1000.00);
        assertThat(objectMapper.readTree(history).path("data").path("content").get(1).path("balanceAfter").asDouble())
                .isEqualTo(500.00);
    }

    @Test
    void purchaseToDealerStockRequiresDealerAndCompanyRejectsDealerId() throws Exception {
        Organization org = fixtures.organization("Inv Beta");
        ProductCategory category = fixtures.category(org.getId(), "Feed", "FEED");
        Product product = fixtures.product(org.getId(), category.getId(), "Beta Feed", "INV-B1");
        Dealer dealer = fixtures.dealer(org.getId(), "Beta Dealer");
        User admin = fixtures.user(org.getId(), "Inv Admin B", "ORGANIZATION_ADMIN");
        String token = loginToken(admin.getUsername(), fixtures.password());

        purchase(token, purchaseBody(product.getId(), "10.00", "DEALER", null))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BUSINESS_ERROR"));

        purchase(token, purchaseBody(product.getId(), "10.00", "COMPANY", dealer.getId()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BUSINESS_ERROR"));

        purchase(token, purchaseBody(product.getId(), "10.00", "DEALER", dealer.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.stockPoint").value("DEALER"))
                .andExpect(jsonPath("$.data.dealerId").value(dealer.getId()));
    }

    @Test
    void transferFromCompanyToDealerUpdatesBothBalancesAndCreatesLinkedTransactions() throws Exception {
        Organization org = fixtures.organization("Inv Gamma");
        ProductCategory category = fixtures.category(org.getId(), "Feed", "FEED");
        Product product = fixtures.product(org.getId(), category.getId(), "Gamma Feed", "INV-C1");
        Dealer dealer = fixtures.dealer(org.getId(), "Gamma Dealer");
        User admin = fixtures.user(org.getId(), "Inv Admin C", "ORGANIZATION_ADMIN");
        String token = loginToken(admin.getUsername(), fixtures.password());

        purchase(token, purchaseBody(product.getId(), "1000.00")).andExpect(status().isOk());

        transfer(token, transferBody(product.getId(), "100.00", "COMPANY", null, "DEALER", dealer.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.from.quantity").value(900.00))
                .andExpect(jsonPath("$.data.to.quantity").value(100.00))
                .andExpect(jsonPath("$.data.to.dealerId").value(dealer.getId()));

        assertThat(companyRow(org.getId(), product.getId()).getQuantity()).isEqualByComparingTo("900.00");
        assertThat(dealerRow(org.getId(), product.getId(), dealer.getId()).getQuantity())
                .isEqualByComparingTo("100.00");

        String history = getAuthed(token, "/api/v1/inventory/transactions?type=TRANSFER_OUT")
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertThat(objectMapper.readTree(history).path("data").path("totalElements").asInt()).isEqualTo(1);
        assertThat(objectMapper.readTree(history).path("data").path("content").get(0).path("quantity").asDouble())
                .isEqualTo(-100.00);

        String inbound = getAuthed(token, "/api/v1/inventory/transactions?type=TRANSFER_IN")
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        long outId = objectMapper.readTree(history).path("data").path("content").get(0).path("id").asLong();
        long inRef = objectMapper.readTree(inbound).path("data").path("content").get(0).path("referenceId").asLong();
        assertThat(inRef).isEqualTo(outId);
    }

    @Test
    void transferBetweenDealersAndBackToCompany() throws Exception {
        Organization org = fixtures.organization("Inv Delta");
        ProductCategory category = fixtures.category(org.getId(), "Feed", "FEED");
        Product product = fixtures.product(org.getId(), category.getId(), "Delta Feed", "INV-D1");
        Dealer dealerA = fixtures.dealer(org.getId(), "Delta Dealer A");
        Dealer dealerB = fixtures.dealer(org.getId(), "Delta Dealer B");
        User admin = fixtures.user(org.getId(), "Inv Admin D", "ORGANIZATION_ADMIN");
        String token = loginToken(admin.getUsername(), fixtures.password());

        purchase(token, purchaseBody(product.getId(), "1000.00")).andExpect(status().isOk());
        transfer(token, transferBody(product.getId(), "100.00", "COMPANY", null, "DEALER", dealerA.getId()))
                .andExpect(status().isOk());
        transfer(token, transferBody(product.getId(), "50.00", "COMPANY", null, "DEALER", dealerB.getId()))
                .andExpect(status().isOk());

        transfer(token, transferBody(product.getId(), "20.00", "DEALER", dealerA.getId(), "DEALER", dealerB.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.from.quantity").value(80.00))
                .andExpect(jsonPath("$.data.to.quantity").value(70.00));

        transfer(token, transferBody(product.getId(), "10.00", "DEALER", dealerA.getId(), "COMPANY", null))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.from.quantity").value(70.00))
                .andExpect(jsonPath("$.data.to.quantity").value(860.00));

        assertThat(dealerRow(org.getId(), product.getId(), dealerA.getId()).getQuantity())
                .isEqualByComparingTo("70.00");
        assertThat(dealerRow(org.getId(), product.getId(), dealerB.getId()).getQuantity())
                .isEqualByComparingTo("70.00");
        assertThat(companyRow(org.getId(), product.getId()).getQuantity()).isEqualByComparingTo("860.00");
    }

    @Test
    void transferToSameStockPointIsRejected() throws Exception {
        Organization org = fixtures.organization("Inv Epsilon");
        ProductCategory category = fixtures.category(org.getId(), "Feed", "FEED");
        Product product = fixtures.product(org.getId(), category.getId(), "Epsilon Feed", "INV-E1");
        User admin = fixtures.user(org.getId(), "Inv Admin E", "ORGANIZATION_ADMIN");
        String token = loginToken(admin.getUsername(), fixtures.password());

        purchase(token, purchaseBody(product.getId(), "10.00")).andExpect(status().isOk());
        transfer(token, transferBody(product.getId(), "5.00", "COMPANY", null, "COMPANY", null))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BUSINESS_ERROR"));
    }

    @Test
    void adjustmentSupportsPositiveAndNegativeDeltas() throws Exception {
        Organization org = fixtures.organization("Inv Zeta");
        ProductCategory category = fixtures.category(org.getId(), "Feed", "FEED");
        Product product = fixtures.product(org.getId(), category.getId(), "Zeta Feed", "INV-Z1");
        User admin = fixtures.user(org.getId(), "Inv Admin F", "ORGANIZATION_ADMIN");
        String token = loginToken(admin.getUsername(), fixtures.password());

        purchase(token, purchaseBody(product.getId(), "100.00")).andExpect(status().isOk());
        adjust(token, Map.of("productId", product.getId(), "quantity", "25.00"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.quantity").value(125.00));
        adjust(token, Map.of("productId", product.getId(), "quantity", "-40.00"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.quantity").value(85.00));

        adjust(token, Map.of("productId", product.getId(), "quantity", "0"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BUSINESS_ERROR"));
    }

    @Test
    void returnAddsStockBackAndRecordsReturnTransaction() throws Exception {
        Organization org = fixtures.organization("Inv Eta");
        ProductCategory category = fixtures.category(org.getId(), "Feed", "FEED");
        Product product = fixtures.product(org.getId(), category.getId(), "Eta Feed", "INV-H1");
        User admin = fixtures.user(org.getId(), "Inv Admin G", "ORGANIZATION_ADMIN");
        String token = loginToken(admin.getUsername(), fixtures.password());

        purchase(token, purchaseBody(product.getId(), "100.00")).andExpect(status().isOk());
        returnStock(token, Map.of("productId", product.getId(), "quantity", "30.00"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.quantity").value(130.00));

        String history = getAuthed(token, "/api/v1/inventory/transactions?type=RETURN")
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertThat(objectMapper.readTree(history).path("data").path("totalElements").asInt()).isEqualTo(1);
    }

    @Test
    void insufficientStockReturns409AndDoesNotOverdraw() throws Exception {
        Organization org = fixtures.organization("Inv Theta");
        ProductCategory category = fixtures.category(org.getId(), "Feed", "FEED");
        Product product = fixtures.product(org.getId(), category.getId(), "Theta Feed", "INV-I1");
        Dealer dealer = fixtures.dealer(org.getId(), "Theta Dealer");
        User admin = fixtures.user(org.getId(), "Inv Admin H", "ORGANIZATION_ADMIN");
        String token = loginToken(admin.getUsername(), fixtures.password());

        purchase(token, purchaseBody(product.getId(), "10.00")).andExpect(status().isOk());
        adjust(token, Map.of("productId", product.getId(), "quantity", "-12.00"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INSUFFICIENT_STOCK"));

        transfer(token, transferBody(product.getId(), "15.00", "COMPANY", null, "DEALER", dealer.getId()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INSUFFICIENT_STOCK"));
    }

    @Test
    void zeroOrNegativeQuantityRejected() throws Exception {
        Organization org = fixtures.organization("Inv Iota");
        ProductCategory category = fixtures.category(org.getId(), "Feed", "FEED");
        Product product = fixtures.product(org.getId(), category.getId(), "Iota Feed", "INV-J1");
        User admin = fixtures.user(org.getId(), "Inv Admin I", "ORGANIZATION_ADMIN");
        String token = loginToken(admin.getUsername(), fixtures.password());

        purchase(token, purchaseBody(product.getId(), "0")).andExpect(status().isBadRequest());
        purchase(token, purchaseBody(product.getId(), "-5.00")).andExpect(status().isBadRequest());
        returnStock(token, Map.of("productId", product.getId(), "quantity", "0"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void companyInventoryIsUniquePerProduct() throws Exception {
        Organization org = fixtures.organization("Inv Kappa");
        ProductCategory category = fixtures.category(org.getId(), "Feed", "FEED");
        Product product = fixtures.product(org.getId(), category.getId(), "Kappa Feed", "INV-K1");
        User admin = fixtures.user(org.getId(), "Inv Admin J", "ORGANIZATION_ADMIN");
        String token = loginToken(admin.getUsername(), fixtures.password());

        purchase(token, purchaseBody(product.getId(), "10.00")).andExpect(status().isOk());
        purchase(token, purchaseBody(product.getId(), "20.00")).andExpect(status().isOk());
        returnStock(token, Map.of("productId", product.getId(), "quantity", "5.00")).andExpect(status().isOk());

        long rows = inventoryRepository.findAll().stream()
                .filter(i -> i.getOrganizationId().equals(org.getId())
                        && i.getStockPoint() == StockPoint.COMPANY)
                .count();
        assertThat(rows).isEqualTo(1);
        assertThat(companyRow(org.getId(), product.getId()).getQuantity()).isEqualByComparingTo("35.00");
    }

    @Test
    void dealerInventoryIsUniquePerDealer() throws Exception {
        Organization org = fixtures.organization("Inv Lambda");
        ProductCategory category = fixtures.category(org.getId(), "Feed", "FEED");
        Product product = fixtures.product(org.getId(), category.getId(), "Lambda Feed", "INV-L1");
        Dealer dealerA = fixtures.dealer(org.getId(), "Lambda A");
        Dealer dealerB = fixtures.dealer(org.getId(), "Lambda B");
        User admin = fixtures.user(org.getId(), "Inv Admin K", "ORGANIZATION_ADMIN");
        String token = loginToken(admin.getUsername(), fixtures.password());

        purchase(token, purchaseBody(product.getId(), "10.00", "DEALER", dealerA.getId())).andExpect(status().isOk());
        purchase(token, purchaseBody(product.getId(), "15.00", "DEALER", dealerA.getId())).andExpect(status().isOk());
        purchase(token, purchaseBody(product.getId(), "20.00", "DEALER", dealerB.getId())).andExpect(status().isOk());

        assertThat(dealerRow(org.getId(), product.getId(), dealerA.getId()).getQuantity())
                .isEqualByComparingTo("25.00");
        assertThat(dealerRow(org.getId(), product.getId(), dealerB.getId()).getQuantity())
                .isEqualByComparingTo("20.00");
        long dealerRows = inventoryRepository.findAll().stream()
                .filter(i -> i.getOrganizationId().equals(org.getId())
                        && i.getStockPoint() == StockPoint.DEALER)
                .count();
        assertThat(dealerRows).isEqualTo(2);
    }

    @Test
    void productOrganizationMismatchIsRejected() throws Exception {
        Organization orgA = fixtures.organization("Inv Mu");
        Organization orgB = fixtures.organization("Inv Nu");
        ProductCategory categoryA = fixtures.category(orgA.getId(), "Feed", "FEED");
        Product productA = fixtures.product(orgA.getId(), categoryA.getId(), "Mu Feed", "INV-M1");
        User adminB = fixtures.user(orgB.getId(), "Inv Admin L", "ORGANIZATION_ADMIN");
        String tokenB = loginToken(adminB.getUsername(), fixtures.password());

        purchase(tokenB, purchaseBody(productA.getId(), "10.00"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BUSINESS_ERROR"));

        adjust(tokenB, Map.of("productId", productA.getId(), "quantity", "5.00"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void dealerOrganizationMismatchIsRejected() throws Exception {
        Organization orgA = fixtures.organization("Inv Xi");
        Organization orgB = fixtures.organization("Inv Omicron");
        ProductCategory categoryA = fixtures.category(orgA.getId(), "Feed", "FEED");
        Product productA = fixtures.product(orgA.getId(), categoryA.getId(), "Xi Feed", "INV-X1");
        Dealer dealerB = fixtures.dealer(orgB.getId(), "Foreign Dealer");
        User adminA = fixtures.user(orgA.getId(), "Inv Admin M", "ORGANIZATION_ADMIN");
        String tokenA = loginToken(adminA.getUsername(), fixtures.password());

        purchase(tokenA, purchaseBody(productA.getId(), "100.00")).andExpect(status().isOk());

        transfer(tokenA, transferBody(productA.getId(), "10.00", "COMPANY", null, "DEALER", dealerB.getId()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BUSINESS_ERROR"));

        purchase(tokenA, purchaseBody(productA.getId(), "10.00", "DEALER", dealerB.getId()))
                .andExpect(status().isBadRequest());
    }

    @Test
    void tenantIsolationPreventsCrossOrganizationAccess() throws Exception {
        Organization orgA = fixtures.organization("Inv Pi");
        Organization orgB = fixtures.organization("Inv Rho");
        ProductCategory categoryA = fixtures.category(orgA.getId(), "Feed", "FEED");
        Product productA = fixtures.product(orgA.getId(), categoryA.getId(), "Pi Feed", "INV-P1");
        User adminA = fixtures.user(orgA.getId(), "Inv Admin N", "ORGANIZATION_ADMIN");
        User adminB = fixtures.user(orgB.getId(), "Inv Admin O", "ORGANIZATION_ADMIN");
        String tokenA = loginToken(adminA.getUsername(), fixtures.password());
        String tokenB = loginToken(adminB.getUsername(), fixtures.password());

        String response = purchase(tokenA, purchaseBody(productA.getId(), "10.00"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        long inventoryId = objectMapper.readTree(response).path("data").path("id").asLong();

        getAuthed(tokenB, "/api/v1/inventory/" + inventoryId).andExpect(status().isNotFound());

        String listA = getAuthed(tokenA, "/api/v1/inventory")
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        String listB = getAuthed(tokenB, "/api/v1/inventory")
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertThat(objectMapper.readTree(listA).path("data").path("totalElements").asInt()).isEqualTo(1);
        assertThat(objectMapper.readTree(listB).path("data").path("totalElements").asInt()).isEqualTo(0);
    }

    @Test
    void dealerUserSeesOnlyOwnDealerStock() throws Exception {
        Organization org = fixtures.organization("Inv Sigma");
        ProductCategory category = fixtures.category(org.getId(), "Feed", "FEED");
        Product product = fixtures.product(org.getId(), category.getId(), "Sigma Feed", "INV-S1");
        Dealer dealerA = fixtures.dealer(org.getId(), "Sigma A");
        Dealer dealerB = fixtures.dealer(org.getId(), "Sigma B");
        User admin = fixtures.user(org.getId(), "Inv Admin P", "ORGANIZATION_ADMIN");
        User dealerUserA = fixtures.dealerUser(org.getId(), dealerA.getId(), "Inv Dealer A");
        String adminToken = loginToken(admin.getUsername(), fixtures.password());
        String dealerToken = loginToken(dealerUserA.getUsername(), fixtures.password());

        purchase(adminToken, purchaseBody(product.getId(), "100.00", "DEALER", dealerA.getId()))
                .andExpect(status().isOk());
        String dealerBResponse = purchase(adminToken, purchaseBody(product.getId(), "50.00", "DEALER", dealerB.getId()))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        long dealerBInventoryId = objectMapper.readTree(dealerBResponse).path("data").path("id").asLong();

        String list = getAuthed(dealerToken, "/api/v1/inventory")
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertThat(objectMapper.readTree(list).path("data").path("totalElements").asInt()).isEqualTo(1);
        assertThat(objectMapper.readTree(list).path("data").path("content").get(0).path("dealerId").asLong())
                .isEqualTo(dealerA.getId());

        getAuthed(dealerToken, "/api/v1/inventory/" + dealerBInventoryId)
                .andExpect(status().isForbidden());

        String history = getAuthed(dealerToken, "/api/v1/inventory/transactions")
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertThat(objectMapper.readTree(history).path("data").path("totalElements").asInt()).isEqualTo(1);
    }

    @Test
    void roleRestrictionsForInventory() throws Exception {
        Organization org = fixtures.organization("Inv Tau");
        ProductCategory category = fixtures.category(org.getId(), "Feed", "FEED");
        Product product = fixtures.product(org.getId(), category.getId(), "Tau Feed", "INV-T1");
        User admin = fixtures.user(org.getId(), "Inv Admin Q", "ORGANIZATION_ADMIN");
        User accountant = fixtures.user(org.getId(), "Inv Acct Q", "ACCOUNTANT");
        User farmerUser = fixtures.farmerUser(org.getId(), null, "Inv Farmer Q");
        User superAdmin = fixtures.superAdmin("Inv Super Q");
        String adminToken = loginToken(admin.getUsername(), fixtures.password());
        String accountantToken = loginToken(accountant.getUsername(), fixtures.password());
        String farmerToken = loginToken(farmerUser.getUsername(), fixtures.password());
        String superToken = loginToken(superAdmin.getUsername(), fixtures.password());

        purchase(adminToken, purchaseBody(product.getId(), "10.00")).andExpect(status().isOk());

        purchase(accountantToken, purchaseBody(product.getId(), "5.00")).andExpect(status().isForbidden());
        getAuthed(accountantToken, "/api/v1/inventory").andExpect(status().isOk());
        getAuthed(accountantToken, "/api/v1/inventory/transactions").andExpect(status().isOk());

        getAuthed(farmerToken, "/api/v1/inventory").andExpect(status().isForbidden());
        purchase(farmerToken, purchaseBody(product.getId(), "5.00")).andExpect(status().isForbidden());

        getAuthed(superToken, "/api/v1/inventory").andExpect(status().isForbidden());
        purchase(superToken, purchaseBody(product.getId(), "5.00")).andExpect(status().isForbidden());
    }

    @Test
    void transactionHistoryRecordsAllOperationsInOrder() throws Exception {
        Organization org = fixtures.organization("Inv Upsilon");
        ProductCategory category = fixtures.category(org.getId(), "Feed", "FEED");
        Product product = fixtures.product(org.getId(), category.getId(), "Upsilon Feed", "INV-U1");
        Dealer dealer = fixtures.dealer(org.getId(), "Upsilon Dealer");
        User admin = fixtures.user(org.getId(), "Inv Admin R", "ORGANIZATION_ADMIN");
        String token = loginToken(admin.getUsername(), fixtures.password());

        purchase(token, purchaseBody(product.getId(), "100.00")).andExpect(status().isOk());
        purchase(token, purchaseBody(product.getId(), "50.00")).andExpect(status().isOk());
        transfer(token, transferBody(product.getId(), "30.00", "COMPANY", null, "DEALER", dealer.getId()))
                .andExpect(status().isOk());
        adjust(token, Map.of("productId", product.getId(), "quantity", "-10.00")).andExpect(status().isOk());
        returnStock(token, Map.of("productId", product.getId(), "quantity", "5.00")).andExpect(status().isOk());

        String history = getAuthed(token, "/api/v1/inventory/transactions?productId=" + product.getId())
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        var root = objectMapper.readTree(history).path("data");
        assertThat(root.path("totalElements").asInt()).isEqualTo(6);
        assertThat(root.path("content").get(0).path("type").asText()).isEqualTo("RETURN");
        assertThat(root.path("content").get(1).path("type").asText()).isEqualTo("ADJUSTMENT");
        assertThat(root.path("content").get(2).path("type").asText()).isEqualTo("TRANSFER_IN");
        assertThat(root.path("content").get(3).path("type").asText()).isEqualTo("TRANSFER_OUT");
        assertThat(root.path("content").get(4).path("type").asText()).isEqualTo("PURCHASE");
        assertThat(root.path("content").get(5).path("type").asText()).isEqualTo("PURCHASE");
        assertThat(root.path("content").get(2).path("balanceAfter").asDouble()).isEqualTo(30.00);
        assertThat(root.path("content").get(3).path("balanceAfter").asDouble()).isEqualTo(120.00);

        getAuthed(token, "/api/v1/inventory/transactions?type=" + InventoryTransactionType.PURCHASE)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(2));
        getAuthed(token, "/api/v1/inventory/transactions?inventoryId=" + dealerRow(org.getId(), product.getId(), dealer.getId()).getId())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(1));
    }

    @Test
    void inventoryListSupportsFilters() throws Exception {
        Organization org = fixtures.organization("Inv Phi");
        ProductCategory category = fixtures.category(org.getId(), "Feed", "FEED");
        Product product = fixtures.product(org.getId(), category.getId(), "Phi Feed", "INV-PHI");
        Dealer dealer = fixtures.dealer(org.getId(), "Phi Dealer");
        User admin = fixtures.user(org.getId(), "Inv Admin S", "ORGANIZATION_ADMIN");
        String token = loginToken(admin.getUsername(), fixtures.password());

        purchase(token, purchaseBody(product.getId(), "100.00")).andExpect(status().isOk());
        purchase(token, purchaseBody(product.getId(), "40.00", "DEALER", dealer.getId())).andExpect(status().isOk());

        getAuthed(token, "/api/v1/inventory?stockPoint=COMPANY")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(1));

        getAuthed(token, "/api/v1/inventory?stockPoint=DEALER")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(1))
                .andExpect(jsonPath("$.data.content[0].dealerId").value(dealer.getId()));

        getAuthed(token, "/api/v1/inventory?productId=" + product.getId() + "&dealerId=" + dealer.getId())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(1));
    }
}
