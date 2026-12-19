package com.codewalnut.catalog.product;

import com.codewalnut.catalog.search.SearchText;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Document("products")
public class Product {

    @Id
    private String id;
    private String name;
    private String nameKey;
    private Category category;
    private int priceCents;
    private boolean active;

    protected Product() {
    }

    public Product(String id, String name, Category category, int priceCents, boolean active) {
        this.id = id;
        this.name = name;
        this.nameKey = SearchText.normalize(name);
        this.category = category;
        this.priceCents = priceCents;
        this.active = active;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getNameKey() {
        return nameKey;
    }

    public Category getCategory() {
        return category;
    }

    public int getPriceCents() {
        return priceCents;
    }

    public boolean isActive() {
        return active;
    }
}
