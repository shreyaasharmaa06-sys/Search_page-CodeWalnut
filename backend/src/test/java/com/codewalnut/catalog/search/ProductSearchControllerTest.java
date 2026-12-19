package com.codewalnut.catalog.search;

import com.codewalnut.catalog.product.Category;
import com.codewalnut.catalog.product.ProductDto;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ProductSearchController.class)
class ProductSearchControllerTest {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private ProductSearchService searchService;

    @Test
    void passesNormalizedQueryToServiceAndReturnsPublicFields() throws Exception {
        SearchQuery expected = new SearchQuery("alpha", Category.TOOLS, 0, 2);
        when(searchService.search(expected)).thenReturn(SearchResponse.of(
                List.of(new ProductDto("FIX-001", "Alpha Drill", Category.TOOLS, 10_000),
                        new ProductDto("FIX-002", "Alpha Drill", Category.TOOLS, 12_000)),
                expected, 3));

        mvc.perform(get("/api/products/search")
                        .param("q", " ALPHA ").param("category", "TOOLS").param("page", "0").param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].id").value("FIX-001"))
                .andExpect(jsonPath("$.items[0].priceCents").value(10_000))
                .andExpect(jsonPath("$.items[0].nameKey").doesNotExist())
                .andExpect(jsonPath("$.items[0].active").doesNotExist())
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(2))
                .andExpect(jsonPath("$.total").value(3))
                .andExpect(jsonPath("$.totalPages").value(2));
    }

    @ParameterizedTest(name = "{0}={1} -> 400")
    @CsvSource({
            "page,     -1",
            "page,     1001",
            "page,     abc",
            "size,     0",
            "size,     101",
            "size,     abc",
            "category, TO",
            "category, tools"
    })
    void invalidParametersReturn400WithMessage(String name, String value) throws Exception {
        mvc.perform(get("/api/products/search").param(name, value))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").isNotEmpty());

        verify(searchService, never()).search(any());
    }

    @Test
    void queryLongerThan80CharactersReturns400() throws Exception {
        mvc.perform(get("/api/products/search").param("q", "x".repeat(81)))
                .andExpect(status().isBadRequest());

        verify(searchService, never()).search(any());
    }
}
