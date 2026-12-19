package com.codewalnut.catalog.search;

import com.codewalnut.catalog.product.Product;
import com.codewalnut.catalog.product.ProductDto;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ProductSearchService {

    static final Sort SORT = Sort.by(Sort.Order.asc("nameKey"), Sort.Order.asc("_id"));

    private final MongoTemplate mongo;

    public ProductSearchService(MongoTemplate mongo) {
        this.mongo = mongo;
    }

    public SearchResponse search(SearchQuery query) {
        long total = mongo.count(new Query(criteria(query)), Product.class);
        long offset = (long) query.page() * query.size();

        // no point running the find for a page past the end
        List<ProductDto> items = offset >= total
                ? List.of()
                : mongo.find(pagedQuery(query), Product.class).stream().map(ProductDto::from).toList();

        return SearchResponse.of(items, query, total);
    }

    public static Criteria criteria(SearchQuery query) {
        Criteria criteria = Criteria.where("active").is(true);
        if (query.category() != null) {
            criteria.and("category").is(query.category().name());
        }
        if (!query.prefix().isEmpty()) {
            Criteria nameKey = criteria.and("nameKey").gte(query.prefix());
            String upperBound = SearchText.prefixUpperBound(query.prefix());
            if (upperBound != null) {
                nameKey.lt(upperBound);
            }
        }
        return criteria;
    }

    public static Query pagedQuery(SearchQuery query) {
        Query mongoQuery = new Query(criteria(query))
                .with(SORT)
                .skip((long) query.page() * query.size())
                .limit(query.size());
        mongoQuery.fields().include("name", "category", "priceCents");
        return mongoQuery;
    }
}
