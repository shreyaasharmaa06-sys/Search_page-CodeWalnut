package com.codewalnut.catalog.search;

import com.codewalnut.catalog.product.Category;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SearchQueryParserTest {

    @Test
    void appliesDefaults() {
        SearchQuery query = SearchQueryParser.parse(null, null, null, null);

        assertThat(query).isEqualTo(new SearchQuery("", null, 0, 20));
    }

    @Test
    void normalizesQueryAndParsesAllParameters() {
        SearchQuery query = SearchQueryParser.parse(" ALPHA ", " TOOLS ", "1", "2");

        assertThat(query).isEqualTo(new SearchQuery("alpha", Category.TOOLS, 1, 2));
    }

    @Test
    void blankCategoryMeansAllCategories() {
        assertThat(SearchQueryParser.parse("", "   ", null, null).category()).isNull();
    }

    @Test
    void acceptsBoundaryValues() {
        String eighty = "x".repeat(80);
        SearchQuery query = SearchQueryParser.parse("  " + eighty + "  ", null, "1000", "100");

        assertThat(query.prefix()).isEqualTo(eighty);
        assertThat(query.page()).isEqualTo(1000);
        assertThat(query.size()).isEqualTo(100);
        assertThat(SearchQueryParser.parse(null, null, "0", "1").size()).isEqualTo(1);
    }

    @Test
    void rejectsQueryLongerThan80CharactersAfterTrim() {
        assertThatThrownBy(() -> SearchQueryParser.parse("x".repeat(81), null, null, null))
                .isInstanceOf(InvalidSearchRequestException.class)
                .hasMessageContaining("q");
    }

    @ParameterizedTest
    @ValueSource(strings = {"TO", "tools", "Tools", "FOOD"})
    void rejectsUnknownOrWrongCaseCategory(String category) {
        assertThatThrownBy(() -> SearchQueryParser.parse(null, category, null, null))
                .isInstanceOf(InvalidSearchRequestException.class)
                .hasMessageContaining("category");
    }

    @ParameterizedTest
    @CsvSource({
            "-1,   20",
            "1001, 20",
            "abc,  20",
            "1.5,  20",
            "0,    0",
            "0,    101",
            "0,    abc",
            "0,    99999999999"
    })
    void rejectsOutOfRangeOrNonNumericPaging(String page, String size) {
        assertThatThrownBy(() -> SearchQueryParser.parse(null, null, page, size))
                .isInstanceOf(InvalidSearchRequestException.class);
    }
}
