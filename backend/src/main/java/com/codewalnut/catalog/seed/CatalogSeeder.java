package com.codewalnut.catalog.seed;

import com.codewalnut.catalog.product.Category;
import com.codewalnut.catalog.product.Product;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.IndexOptions;
import com.mongodb.client.model.Indexes;
import org.bson.Document;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

// Creates indexes and seeds the 7 spec fixtures + generated items (only when the collection is empty)
@Component
@ConditionalOnProperty(name = "catalog.seed.enabled", havingValue = "true", matchIfMissing = true)
public class CatalogSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(CatalogSeeder.class);
    private static final int BATCH_SIZE = 5_000;

    static final List<Product> FIXTURES = List.of(
            new Product("FIX-001", "Alpha Drill", Category.TOOLS, 10_000, true),
            new Product("FIX-002", "Alpha Drill", Category.TOOLS, 12_000, true),
            new Product("FIX-003", "Alpha Driver", Category.TOOLS, 8_999, true),
            new Product("FIX-004", "Alpha Hidden", Category.TOOLS, 5_000, false),
            new Product("FIX-005", "A+B Adapter", Category.ELECTRONICS, 1_999, true),
            new Product("FIX-006", "AB Adapter", Category.ELECTRONICS, 1_499, true),
            new Product("FIX-007", "Alpha Notebook", Category.OFFICE, 450, true));

    private final MongoTemplate mongo;
    private final int generatedCount;

    public CatalogSeeder(MongoTemplate mongo,
                         @Value("${catalog.seed.generated-count:50000}") int generatedCount) {
        this.mongo = mongo;
        this.generatedCount = generatedCount;
    }

    @Override
    public void run(ApplicationArguments args) {
        createIndexes();
        if (mongo.estimatedCount(Product.class) > 0) {
            log.info("products collection is not empty; skipping seed");
            return;
        }
        mongo.insert(FIXTURES, Product.class);

        Category[] categories = Category.values();
        List<Product> batch = new ArrayList<>(BATCH_SIZE);
        for (int i = 1; i <= generatedCount; i++) {
            String number = String.format("%05d", i);
            batch.add(new Product("ITEM-" + number, "Item " + number, categories[i % categories.length],
                    100 + (i * 7_919) % 99_900, true));
            if (batch.size() == BATCH_SIZE) {
                mongo.insert(batch, Product.class);
                batch.clear();
            }
        }
        if (!batch.isEmpty()) {
            mongo.insert(batch, Product.class);
        }
        log.info("Seeded {} products", FIXTURES.size() + generatedCount);
    }

    // equality fields first (active, category), then the sort fields (nameKey, _id),
    // so results come out of the index already sorted - no in-memory sort
    private void createIndexes() {
        MongoCollection<Document> products = mongo.getCollection(mongo.getCollectionName(Product.class));
        products.createIndex(Indexes.ascending("active", "nameKey", "_id"),
                new IndexOptions().name("active_nameKey_id"));
        products.createIndex(Indexes.ascending("active", "category", "nameKey", "_id"),
                new IndexOptions().name("active_category_nameKey_id"));
    }
}
