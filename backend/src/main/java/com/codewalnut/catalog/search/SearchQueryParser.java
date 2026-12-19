package com.codewalnut.catalog.search;

import com.codewalnut.catalog.product.Category;

import java.util.Arrays;
import java.util.Locale;
import java.util.stream.Collectors;

// page/size come in as strings so "abc" gives the same 400 as an out-of-range number
public final class SearchQueryParser {

    public static final int MAX_QUERY_LENGTH = 80;
    public static final int MAX_PAGE = 1000;
    public static final int MIN_SIZE = 1;
    public static final int MAX_SIZE = 100;
    public static final int DEFAULT_PAGE = 0;
    public static final int DEFAULT_SIZE = 20;

    private static final String CATEGORY_NAMES = Arrays.stream(Category.values())
            .map(Enum::name)
            .collect(Collectors.joining(", "));

    private SearchQueryParser() {
    }

    public static SearchQuery parse(String q, String category, String page, String size) {
        String trimmed = q == null ? "" : q.trim();
        // check length before lowercasing - toLowerCase can change the length for some characters
        if (trimmed.length() > MAX_QUERY_LENGTH) {
            throw new InvalidSearchRequestException("q must be at most " + MAX_QUERY_LENGTH + " characters");
        }
        String prefix = trimmed.toLowerCase(Locale.ROOT);

        return new SearchQuery(
                prefix,
                parseCategory(category),
                parseBoundedInt("page", page, DEFAULT_PAGE, 0, MAX_PAGE),
                parseBoundedInt("size", size, DEFAULT_SIZE, MIN_SIZE, MAX_SIZE));
    }

    private static Category parseCategory(String raw) {
        String value = raw == null ? "" : raw.trim();
        if (value.isEmpty()) {
            return null;
        }
        for (Category category : Category.values()) {
            if (category.name().equals(value)) {
                return category;
            }
        }
        throw new InvalidSearchRequestException("category must be one of " + CATEGORY_NAMES);
    }

    private static int parseBoundedInt(String name, String raw, int defaultValue, int min, int max) {
        if (raw == null || raw.isBlank()) {
            return defaultValue;
        }
        String message = name + " must be an integer between " + min + " and " + max;
        int value;
        try {
            value = Integer.parseInt(raw.trim());
        } catch (NumberFormatException e) {
            throw new InvalidSearchRequestException(message);
        }
        if (value < min || value > max) {
            throw new InvalidSearchRequestException(message);
        }
        return value;
    }
}
