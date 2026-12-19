package com.codewalnut.catalog.search;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class SearchTextTest {

    @Test
    void normalizeTrimsAndLowercases() {
        assertThat(SearchText.normalize("  ALPHA Drill ")).isEqualTo("alpha drill");
        assertThat(SearchText.normalize(null)).isEmpty();
    }

    @Test
    void upperBoundIncrementsLastCharacter() {
        assertThat(SearchText.prefixUpperBound("alpha")).isEqualTo("alphb");
    }

    @Test
    void regexCharactersAreTreatedLiterally() {
        // "a+b" must only match names that literally start with "a+b"
        assertThat(SearchText.prefixUpperBound("a+b")).isEqualTo("a+c");
        assertThat(SearchText.prefixUpperBound(".*")).isEqualTo(".+");
    }

    @Test
    void rangeContainsExactlyTheStringsWithThePrefix() {
        String prefix = "a+b";
        String upper = SearchText.prefixUpperBound(prefix);

        assertThat(inRange("a+b adapter", prefix, upper)).isTrue();
        assertThat(inRange("a+b", prefix, upper)).isTrue();
        assertThat(inRange("ab adapter", prefix, upper)).isFalse();
        assertThat(inRange("a+c", prefix, upper)).isFalse();
    }

    @Test
    void maxCodePointIsCarriedToThePreviousCharacter() {
        String maxChar = new String(Character.toChars(Character.MAX_CODE_POINT));
        assertThat(SearchText.prefixUpperBound("a" + maxChar)).isEqualTo("b");
        assertThat(SearchText.prefixUpperBound(maxChar)).isNull();
    }

    @Test
    void emptyPrefixHasNoUpperBound() {
        assertThat(SearchText.prefixUpperBound("")).isNull();
    }

    private static boolean inRange(String value, String lower, String upper) {
        return value.compareTo(lower) >= 0 && value.compareTo(upper) < 0;
    }
}
