package com.codewalnut.catalog.search;

import java.util.Locale;

public final class SearchText {

    private SearchText() {
    }

    public static String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }

    /**
     * Upper bound for a prefix search, so "starts with p" can be written as p <= nameKey < bound
     * instead of a regex. Mongo compares strings by UTF-8 bytes (= code point order), so we bump
     * the last code point. Returns null if there is no bound (empty prefix).
     */
    public static String prefixUpperBound(String prefix) {
        int[] codePoints = prefix.codePoints().toArray();
        for (int i = codePoints.length - 1; i >= 0; i--) {
            int next = codePoints[i] + 1;
            if (next >= Character.MIN_SURROGATE && next <= Character.MAX_SURROGATE) {
                next = Character.MAX_SURROGATE + 1;
            }
            if (next <= Character.MAX_CODE_POINT) {
                return new String(codePoints, 0, i) + new String(Character.toChars(next));
            }
        }
        return null;
    }
}
