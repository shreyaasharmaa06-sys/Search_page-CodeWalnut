package com.codewalnut.catalog.product;

public record ProductDto(String id, String name, Category category, int priceCents) {

    public static ProductDto from(Product product) {
        return new ProductDto(product.getId(), product.getName(), product.getCategory(), product.getPriceCents());
    }
}
