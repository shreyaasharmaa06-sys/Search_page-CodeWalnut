package com.codewalnut.catalog.search;

import com.codewalnut.catalog.product.Category;
import org.bson.Document;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.MongoDBContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Runs against a real Mongo in Docker; skipped if Docker isn't available.
@SpringBootTest(properties = "catalog.seed.generated-count=300")
@AutoConfigureMockMvc
@Testcontainers(disabledWithoutDocker = true)
class ProductSearchIntegrationTest {

    @Container
    @ServiceConnection
    static MongoDBContainer mongo = new MongoDBContainer("mongo:7.0");

    @Autowired
    private MockMvc mvc;

    @Autowired
    private MongoTemplate mongoTemplate;

    @Test
    void a3_trimmedUppercasePrefixWithCategoryReturnsActiveToolsInOrder() throws Exception {
        mvc.perform(get("/api/products/search").param("q", " ALPHA ").param("category", "TOOLS"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[*].id", contains("FIX-001", "FIX-002", "FIX-003")))
                .andExpect(jsonPath("$.total").value(3));
    }

    @Test
    void a4_regexCharactersAreLiteral() throws Exception {
        mvc.perform(get("/api/products/search").param("q", "A+B"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[*].id", contains("FIX-005")))
                .andExpect(jsonPath("$.total").value(1));

        mvc.perform(get("/api/products/search").param("q", ".*"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items", empty()))
                .andExpect(jsonPath("$.total").value(0))
                .andExpect(jsonPath("$.totalPages").value(0));
    }

    @Test
    void a5_categoryFilterAndInvalidCategory() throws Exception {
        mvc.perform(get("/api/products/search").param("q", "alpha").param("category", "OFFICE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[*].id", contains("FIX-007")));

        mvc.perform(get("/api/products/search").param("category", "TO"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void a6_paginationIsDeterministicAndOutOfRangePageIsEmpty() throws Exception {
        mvc.perform(page(0))
                .andExpect(jsonPath("$.items[*].id", contains("FIX-001", "FIX-002")))
                .andExpect(jsonPath("$.total").value(3))
                .andExpect(jsonPath("$.totalPages").value(2));

        mvc.perform(page(1))
                .andExpect(jsonPath("$.items[*].id", contains("FIX-003")))
                .andExpect(jsonPath("$.total").value(3));

        mvc.perform(page(2))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items", empty()))
                .andExpect(jsonPath("$.total").value(3))
                .andExpect(jsonPath("$.totalPages").value(2));
    }

    @Test
    void a7_noMatchesGivesZeroTotalAndZeroPages() throws Exception {
        mvc.perform(get("/api/products/search").param("q", "zzz-no-such-product"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items", empty()))
                .andExpect(jsonPath("$.total").value(0))
                .andExpect(jsonPath("$.totalPages").value(0));
    }

    @Test
    void inactiveProductsAreNeverReturned() throws Exception {
        mvc.perform(get("/api/products/search").param("q", "alpha hidden"))
                .andExpect(jsonPath("$.total").value(0));

        mvc.perform(get("/api/products/search").param("size", "100"))
                .andExpect(jsonPath("$.items[*].id", not(hasItem("FIX-004"))));
    }

    @Test
    void broadSearchCountsAllActiveProductsAndSortsByNameKeyThenId() throws Exception {
        // 6 active fixtures + 300 items. '+' sorts before 'b' so "a+b adapter" is first
        mvc.perform(get("/api/products/search").param("size", "6"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(306))
                .andExpect(jsonPath("$.totalPages").value(51))
                .andExpect(jsonPath("$.items[*].id",
                        contains("FIX-005", "FIX-006", "FIX-001", "FIX-002", "FIX-003", "FIX-007")));
    }

    @Test
    void a8_queriesUseIndexWithoutCollectionScanOrInMemorySort() {
        List<SearchQuery> shapes = List.of(
                new SearchQuery("", null, 0, 20),
                new SearchQuery("", Category.TOOLS, 0, 20),
                new SearchQuery("alpha", Category.TOOLS, 0, 20),
                new SearchQuery("item", null, 5, 20));

        for (SearchQuery shape : shapes) {
            Query query = ProductSearchService.pagedQuery(shape);
            Document explain = mongoTemplate.getCollection("products")
                    .find(query.getQueryObject())
                    .sort(query.getSortObject())
                    .skip((int) query.getSkip())
                    .limit(query.getLimit())
                    .explain();
            String winningPlan = explain.get("queryPlanner", Document.class)
                    .get("winningPlan", Document.class)
                    .toJson();

            assertThat(winningPlan).as("plan for %s", shape)
                    .contains("IXSCAN")
                    .doesNotContain("COLLSCAN")
                    .doesNotContainPattern("\"stage\"\\s*:\\s*\"SORT\"");
        }
    }

    private static org.springframework.test.web.servlet.RequestBuilder page(int page) {
        return get("/api/products/search")
                .param("q", "alpha").param("category", "TOOLS")
                .param("size", "2").param("page", String.valueOf(page));
    }
}
