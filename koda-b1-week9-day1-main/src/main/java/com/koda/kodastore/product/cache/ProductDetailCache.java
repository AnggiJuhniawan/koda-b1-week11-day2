package com.koda.kodastore.product.cache;

import java.util.Optional;

import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import com.koda.kodastore.product.config.ProductDetailCacheProperties;
import com.koda.kodastore.product.dtos.ProductResponse;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

@Component
@RequiredArgsConstructor
@Slf4j
public class ProductDetailCache {
    private final StringRedisTemplate redisTemplate;
    private final JsonMapper mapper;
    private final ProductDetailCacheProperties properties;
    private static final String PREFIX = "kodastore:v1:product:detail:";

    // key() Membuat cache key
    private String key(long productId) {
        return PREFIX + productId;
    }

    // Lookup Membedakan hasil pembacaan cache
    public record Lookup(Optional<ProductResponse> value,
            boolean canPopulate) {
        // HIT
        public static Lookup hit(ProductResponse response) {
            return new Lookup(
                    Optional.of(response), false);
        }

        // MISS
        public static Lookup miss() {
            return new Lookup(Optional.empty(), true);
        }

        // Redis Unavailable
        public static Lookup unavailable() {
            return new Lookup(Optional.empty(), false);
        }
    }

    // get() MembacaJSON dari REDIS
    public Lookup get(long productId) {
        String cacheKey = key(productId);
        try {
            String json = redisTemplate.opsForValue()
                    .get(cacheKey);
            if (json == null) {
                log.info("CACHE_MISS key={}", cacheKey);
                return Lookup.miss();
            }
            ProductResponse response = mapper.readValue(json, ProductResponse.class);
            if (response == null || response.id() != productId
                    || response.name() == null
                    || response.price() == null) {
                log.warn("CACHE_INVALID_VALUE key={}", cacheKey);
                return Lookup.miss();
            }
            log.info("CACHE_HIT key={}", cacheKey);
            return Lookup.hit(response);
        } catch (JacksonException e) {
            log.warn("CACHE_DESERIALZATION_FAILED key={} type={}",
                    cacheKey, e.getClass().getSimpleName());
            return Lookup.miss();
        } catch (DataAccessException e) {
            log.warn("CACHE_READ_FAILED key={} type={}",
                    cacheKey, e.getClass().getSimpleName());
            return Lookup.unavailable();
        }
    }

    // put() Menyimpan reseponse DTO sebagai JSON
    public void put(ProductResponse response) {
        String cacheKey = key(response.id());
        try {
            String json = mapper.writeValueAsString(response);
            redisTemplate.opsForValue().set(cacheKey,
                    json, properties.ttl());
            log.info(
                    "CACHE_SET key={} ttlSeconds={}",
                    cacheKey,
                    properties.ttl().toSeconds());
        } catch (JacksonException | DataAccessException ex) {
            log.warn(
                    "CACHE_WRITE_FAILED key={} type={}",
                    cacheKey,
                    ex.getClass().getSimpleName());
        }
    }

    // evict() Menghapus cache
    public void evict(long productId) {
        String cacheKey = key(productId);

        try {
            Boolean deleted = redisTemplate.delete(cacheKey);
            log.info(
                    "CACHE_EVICT key={} deleted={}",
                    cacheKey,
                    Boolean.TRUE.equals(deleted));
        } catch (DataAccessException ex) {
            log.warn(
                    "CACHE_EVICT_FAILED key={} type={}",
                    cacheKey,
                    ex.getClass().getSimpleName());
        }
    }
}
