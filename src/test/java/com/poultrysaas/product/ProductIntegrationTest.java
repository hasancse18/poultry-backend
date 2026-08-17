package com.poultrysaas.product;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.poultrysaas.common.AbstractIntegrationTest;
import com.poultrysaas.organization.entity.Organization;
import com.poultrysaas.product.dto.ProductCreateRequest;
import com.poultrysaas.product.entity.Product;
import com.poultrysaas.product.repository.ProductRepository;
import com.poultrysaas.productcategory.entity.ProductCategory;
import com.poultrysaas.user.entity.User;
import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

class ProductIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private ProductRepository productRepository;

    private ProductCreateRequest request(Long categoryId, String name, String sku) {
        return new ProductCreateRequest(categoryId, name, sku, "BAG",
                new BigDecimal("150.00"), new BigDecimal("200.00"));
    }

    private ResultActions createProduct(String token, Object body) throws Exception {
        return performAuthed(post("/api/v1/products")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)), token);
    }

    @Test
    void createProductWithSameOrgCategory() throws Exception {
        Organization org = fixtures.organization("Product Alpha");
        ProductCategory category = fixtures.category(org.getId(), "Feed", "FEED");
        User admin = fixtures.user(org.getId(), "Product Admin A", "ORGANIZATION_ADMIN");
        String token = loginToken(admin.getUsername(), fixtures.password());

        createProduct(token, request(category.getId(), "Broiler Feed", "SKU-A1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.categoryId").value(category.getId()))
                .andExpect(jsonPath("$.data.organizationId").value(org.getId()))
                .andExpect(jsonPath("$.data.sku").value("SKU-A1"))
                .andExpect(jsonPath("$.data.purchasePrice").value(150.00))
                .andExpect(jsonPath("$.data.sellingPrice").value(200.00));
    }

    @Test
    void createProductWithCrossOrgCategoryReturns400() throws Exception {
        Organization orgA = fixtures.organization("Product Beta");
        Organization orgB = fixtures.organization("Product Gamma");
        ProductCategory categoryB = fixtures.category(orgB.getId(), "Foreign Feed", "FFEED");
        User adminA = fixtures.user(orgA.getId(), "Product Admin B", "ORGANIZATION_ADMIN");
        String token = loginToken(adminA.getUsername(), fixtures.password());

        createProduct(token, request(categoryB.getId(), "Beta Product", "SKU-B1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BUSINESS_ERROR"));
    }

    @Test
    void createProductWithNonexistentCategoryReturns400() throws Exception {
        Organization org = fixtures.organization("Product Delta");
        User admin = fixtures.user(org.getId(), "Product Admin C", "ORGANIZATION_ADMIN");
        String token = loginToken(admin.getUsername(), fixtures.password());

        createProduct(token, request(999999L, "Delta Product", "SKU-D1"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void skuMustBeUniqueWithinOrganization() throws Exception {
        Organization orgA = fixtures.organization("Product Epsilon");
        Organization orgB = fixtures.organization("Product Zeta");
        ProductCategory catA = fixtures.category(orgA.getId(), "Feed", "FEED");
        ProductCategory catB = fixtures.category(orgB.getId(), "Feed", "FEED");
        User adminA = fixtures.user(orgA.getId(), "Product Admin D", "ORGANIZATION_ADMIN");
        User adminB = fixtures.user(orgB.getId(), "Product Admin E", "ORGANIZATION_ADMIN");
        String tokenA = loginToken(adminA.getUsername(), fixtures.password());
        String tokenB = loginToken(adminB.getUsername(), fixtures.password());

        createProduct(tokenA, request(catA.getId(), "Epsilon Feed", "SHARED-SKU"))
                .andExpect(status().isOk());

        createProduct(tokenA, request(catA.getId(), "Epsilon Feed Dupe", "shared-sku"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BUSINESS_ERROR"));

        createProduct(tokenB, request(catB.getId(), "Zeta Feed", "SHARED-SKU"))
                .andExpect(status().isOk());
    }

    @Test
    void skuIsNormalizedToUppercase() throws Exception {
        Organization org = fixtures.organization("Product Eta");
        ProductCategory category = fixtures.category(org.getId(), "Medicine", "MED");
        User admin = fixtures.user(org.getId(), "Product Admin F", "ORGANIZATION_ADMIN");
        String token = loginToken(admin.getUsername(), fixtures.password());

        String response = createProduct(token, request(category.getId(), "Eta Med", "eta-med"))
                .andReturn().getResponse().getContentAsString();
        assertEquals("ETA-MED",
                objectMapper.readTree(response).path("data").path("sku").asText());
    }

    @Test
    void negativePricesReturn400() throws Exception {
        Organization org = fixtures.organization("Product Theta");
        ProductCategory category = fixtures.category(org.getId(), "Equipment", "EQUIP");
        User admin = fixtures.user(org.getId(), "Product Admin G", "ORGANIZATION_ADMIN");
        String token = loginToken(admin.getUsername(), fixtures.password());

        createProduct(token, new ProductCreateRequest(category.getId(), "Weigh Scale", "SKU-T1", "PCS",
                new BigDecimal("-1.00"), new BigDecimal("10.00")))
                .andExpect(status().isBadRequest());

        createProduct(token, new ProductCreateRequest(category.getId(), "Weigh Scale", "SKU-T2", "PCS",
                new BigDecimal("5.00"), new BigDecimal("-2.00")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void listProductsSupportsCategorySearchAndStatusFilters() throws Exception {
        Organization org = fixtures.organization("Product Iota");
        ProductCategory feed = fixtures.category(org.getId(), "Feed", "FEED");
        ProductCategory med = fixtures.category(org.getId(), "Medicine", "MED");
        User admin = fixtures.user(org.getId(), "Product Admin H", "ORGANIZATION_ADMIN");
        String token = loginToken(admin.getUsername(), fixtures.password());

        createProduct(token, request(feed.getId(), "Broiler Feed", "SKU-I1")).andExpect(status().isOk());
        createProduct(token, request(feed.getId(), "Layer Feed", "SKU-I2")).andExpect(status().isOk());
        createProduct(token, request(med.getId(), "Vitamin", "SKU-I3")).andExpect(status().isOk());

        getAuthed(token, "/api/v1/products?categoryId=" + feed.getId())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(2));

        getAuthed(token, "/api/v1/products?search=vitamin")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(1))
                .andExpect(jsonPath("$.data.content[0].name").value("Vitamin"));

        String response = getAuthed(token, "/api/v1/products?search=Layer&page=0&size=10")
                .andReturn().getResponse().getContentAsString();
        long layerId = objectMapper.readTree(response).path("data").path("content").get(0).path("id").asLong();
        performAuthed(delete("/api/v1/products/" + layerId), token)
                .andExpect(status().isOk());

        getAuthed(token, "/api/v1/products?status=INACTIVE")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(1))
                .andExpect(jsonPath("$.data.content[0].id").value(layerId));
    }

    @Test
    void getAndUpdateProductCrossOrganizationIsolation() throws Exception {
        Organization orgA = fixtures.organization("Product Kappa");
        Organization orgB = fixtures.organization("Product Lambda");
        ProductCategory catA = fixtures.category(orgA.getId(), "Feed", "FEED");
        User adminA = fixtures.user(orgA.getId(), "Product Admin I", "ORGANIZATION_ADMIN");
        User adminB = fixtures.user(orgB.getId(), "Product Admin J", "ORGANIZATION_ADMIN");
        String tokenA = loginToken(adminA.getUsername(), fixtures.password());
        String tokenB = loginToken(adminB.getUsername(), fixtures.password());

        String response = createProduct(tokenA, request(catA.getId(), "Kappa Product", "SKU-K1"))
                .andReturn().getResponse().getContentAsString();
        long productId = objectMapper.readTree(response).path("data").path("id").asLong();

        getAuthed(tokenA, "/api/v1/products/" + productId)
                .andExpect(status().isOk());
        getAuthed(tokenB, "/api/v1/products/" + productId)
                .andExpect(status().isNotFound());

        Map<String, Object> updateBody = new LinkedHashMap<>();
        updateBody.put("categoryId", catA.getId());
        updateBody.put("name", "Kappa Renamed");
        updateBody.put("sku", "SKU-K1");
        updateBody.put("unit", null);
        updateBody.put("purchasePrice", "160.00");
        updateBody.put("sellingPrice", "220.00");
        updateBody.put("status", "ACTIVE");
        performAuthed(put("/api/v1/products/" + productId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateBody)), tokenA)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.name").value("Kappa Renamed"));

        performAuthed(put("/api/v1/products/" + productId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateBody)), tokenB)
                .andExpect(status().isNotFound());
    }

    @Test
    void deleteProductIsSoftDelete() throws Exception {
        Organization org = fixtures.organization("Product Mu");
        ProductCategory category = fixtures.category(org.getId(), "Chick", "CHICK");
        User admin = fixtures.user(org.getId(), "Product Admin K", "ORGANIZATION_ADMIN");
        String token = loginToken(admin.getUsername(), fixtures.password());

        String response = createProduct(token, request(category.getId(), "Mu Chick", "SKU-M1"))
                .andReturn().getResponse().getContentAsString();
        long productId = objectMapper.readTree(response).path("data").path("id").asLong();

        performAuthed(delete("/api/v1/products/" + productId), token)
                .andExpect(status().isOk());

        Product persisted = productRepository.findById(productId).orElseThrow();
        assertThat(persisted.getStatus().name()).isEqualTo("INACTIVE");
    }

    @Test
    void roleRestrictionsForProductWriteAndRead() throws Exception {
        Organization org = fixtures.organization("Product Nu");
        ProductCategory category = fixtures.category(org.getId(), "Feed", "FEED");
        User accountant = fixtures.user(org.getId(), "Product Accountant L", "ACCOUNTANT");
        User dealerUser = fixtures.dealerUser(org.getId(), null, "Product Dealer L");
        User farmerUser = fixtures.farmerUser(org.getId(), null, "Product Farmer L");

        createProduct(loginToken(accountant.getUsername(), fixtures.password()),
                request(category.getId(), "Nu Feed", "SKU-N1"))
                .andExpect(status().isForbidden());

        getAuthed(loginToken(accountant.getUsername(), fixtures.password()), "/api/v1/products")
                .andExpect(status().isOk());

        getAuthed(loginToken(dealerUser.getUsername(), fixtures.password()), "/api/v1/products")
                .andExpect(status().isOk());

        getAuthed(loginToken(farmerUser.getUsername(), fixtures.password()), "/api/v1/products")
                .andExpect(status().isOk());
    }
}
