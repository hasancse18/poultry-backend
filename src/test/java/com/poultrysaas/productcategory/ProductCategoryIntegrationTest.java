package com.poultrysaas.productcategory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.poultrysaas.common.AbstractIntegrationTest;
import com.poultrysaas.organization.entity.Organization;
import com.poultrysaas.productcategory.dto.ProductCategoryCreateRequest;
import com.poultrysaas.productcategory.entity.ProductCategory;
import com.poultrysaas.productcategory.repository.ProductCategoryRepository;
import com.poultrysaas.user.entity.User;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

class ProductCategoryIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private ProductCategoryRepository categoryRepository;

    private ResultActions createCategory(String token, Object body) throws Exception {
        return performAuthed(post("/api/v1/product-categories")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)), token);
    }

    @Test
    void createCategoryByOrgAdmin() throws Exception {
        Organization org = fixtures.organization("Category Alpha");
        User admin = fixtures.user(org.getId(), "Category Admin A", "ORGANIZATION_ADMIN");
        String token = loginToken(admin.getUsername(), fixtures.password());

        createCategory(token, new ProductCategoryCreateRequest("Day Old Chick", "CHICK"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.name").value("Day Old Chick"))
                .andExpect(jsonPath("$.data.organizationId").value(org.getId()));
    }

    @Test
    void duplicateCodeSameOrgReturns400() throws Exception {
        Organization org = fixtures.organization("Category Beta");
        User admin = fixtures.user(org.getId(), "Category Admin B", "ORGANIZATION_ADMIN");
        String token = loginToken(admin.getUsername(), fixtures.password());

        createCategory(token, new ProductCategoryCreateRequest("Feed", "FEED"))
                .andExpect(status().isOk());
        createCategory(token, new ProductCategoryCreateRequest("Another Feed", "FEED"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void sameCodeDifferentOrgIsAllowed() throws Exception {
        Organization orgA = fixtures.organization("Category Gamma");
        Organization orgB = fixtures.organization("Category Delta");
        User adminA = fixtures.user(orgA.getId(), "Category Admin C", "ORGANIZATION_ADMIN");
        User adminB = fixtures.user(orgB.getId(), "Category Admin D", "ORGANIZATION_ADMIN");

        createCategory(loginToken(adminA.getUsername(), fixtures.password()),
                new ProductCategoryCreateRequest("Medicine", "MED"))
                .andExpect(status().isOk());
        createCategory(loginToken(adminB.getUsername(), fixtures.password()),
                new ProductCategoryCreateRequest("Medicine", "MED"))
                .andExpect(status().isOk());
    }

    @Test
    void getCategoryCrossOrganizationIsolation() throws Exception {
        Organization orgA = fixtures.organization("Category Epsilon");
        Organization orgB = fixtures.organization("Category Zeta");
        User adminA = fixtures.user(orgA.getId(), "Category Admin E", "ORGANIZATION_ADMIN");
        User adminB = fixtures.user(orgB.getId(), "Category Admin F", "ORGANIZATION_ADMIN");
        ProductCategory categoryA = fixtures.category(orgA.getId(), "Epsilon Category", "EPS");

        getAuthed(loginToken(adminA.getUsername(), fixtures.password()),
                "/api/v1/product-categories/" + categoryA.getId())
                .andExpect(status().isOk());

        getAuthed(loginToken(adminB.getUsername(), fixtures.password()),
                "/api/v1/product-categories/" + categoryA.getId())
                .andExpect(status().isNotFound());
    }

    @Test
    void roleRestrictionsForCategoryWriteAndRead() throws Exception {
        Organization org = fixtures.organization("Category Eta");
        User accountant = fixtures.user(org.getId(), "Category Accountant G", "ACCOUNTANT");
        String token = loginToken(accountant.getUsername(), fixtures.password());

        createCategory(token, new ProductCategoryCreateRequest("Equipment", "EQUIP"))
                .andExpect(status().isForbidden());

        getAuthed(token, "/api/v1/product-categories")
                .andExpect(status().isOk());
    }

    @Test
    void standardCategoriesAreSeededWhenOrganizationIsCreated() throws Exception {
        User superAdmin = fixtures.superAdmin("Category Super H");
        String superToken = loginToken(superAdmin.getUsername(), fixtures.password());

        Map<String, Object> orgBody = new LinkedHashMap<>();
        orgBody.put("name", "Seeded Org");
        orgBody.put("code", "SEED" + System.nanoTime() % 100000);
        String orgResponse = performAuthed(post("/api/v1/organizations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(orgBody)), superToken)
                .andReturn().getResponse().getContentAsString();
        long orgId = objectMapper.readTree(orgResponse).path("data").path("id").asLong();

        User admin = fixtures.user(orgId, "Seeded Admin", "ORGANIZATION_ADMIN");
        String token = loginToken(admin.getUsername(), fixtures.password());

        getAuthed(token, "/api/v1/product-categories?size=50")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(6))
                .andExpect(jsonPath("$.data.content[*].code")
                        .value(containsInAnyOrder("CHICK", "FEED", "MEDICINE", "VACCINE", "EQUIPMENT", "OTHER")));
    }

    @Test
    void updateAndDeleteCategory() throws Exception {
        Organization org = fixtures.organization("Category Theta");
        User admin = fixtures.user(org.getId(), "Category Admin I", "ORGANIZATION_ADMIN");
        String token = loginToken(admin.getUsername(), fixtures.password());

        ProductCategory category = fixtures.category(org.getId(), "Theta Category", "THE");

        Map<String, Object> updateBody = new LinkedHashMap<>();
        updateBody.put("name", "Theta Renamed");
        updateBody.put("code", "THE2");
        updateBody.put("status", "ACTIVE");
        performAuthed(put("/api/v1/product-categories/" + category.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateBody)), token)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.name").value("Theta Renamed"));

        performAuthed(delete("/api/v1/product-categories/" + category.getId()), token)
                .andExpect(status().isOk());

        ProductCategory persisted = categoryRepository.findById(category.getId()).orElseThrow();
        assertThat(persisted.getStatus().name()).isEqualTo("INACTIVE");
    }
}
