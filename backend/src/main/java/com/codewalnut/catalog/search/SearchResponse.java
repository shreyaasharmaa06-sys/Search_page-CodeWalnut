package com.codewalnut.catalog.search;

import com.codewalnut.catalog.product.ProductDto;

import java.util.List;

public record SearchResponse(List<ProductDto> items, int page, int size, long total, long totalPages) {

    public static SearchResponse of(List<ProductDto> items, SearchQuery query, long total) {
        long totalPages = total == 0 ? 0 : (total + query.size() - 1) / query.size();
        return new SearchResponse(items, query.page(), query.size(), total, totalPages);
    }
}
