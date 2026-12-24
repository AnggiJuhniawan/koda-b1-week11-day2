package com.koda.kodastore.product.config;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "kodastore.cache.product-detail")
public record ProductDetailCacheProperties(Duration ttl) {
    public ProductDetailCacheProperties {
        if (ttl == null || ttl.isZero() || ttl.isNegative()) {
            throw new IllegalArgumentException(
                    "Product detail cache TTL harus positif");
        }
    }
}
