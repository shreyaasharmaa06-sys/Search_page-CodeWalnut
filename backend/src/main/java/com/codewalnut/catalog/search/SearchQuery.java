package com.codewalnut.catalog.search;

import com.codewalnut.catalog.product.Category;

// category == null means all categories
public record SearchQuery(String prefix, Category category, int page, int size) {
}
