package com.koda.kodastore.product.services;

import java.util.Optional;

import org.springframework.stereotype.Service;

import com.koda.kodastore.product.cache.ProductDetailCache;
import com.koda.kodastore.product.dtos.ProductResponse;
import com.koda.kodastore.product.exception.InvalidProductRequestException;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class ProductDetailService {
    private final ProductService productService;
    private final ProductDetailCache cache;

    public Optional<ProductResponse> findById(long id) {
        if (id <= 0) {
            throw new InvalidProductRequestException(
                    "Product ID harus lebih dari 0");
        }
        var cached = cache.get(id);
        if (cached.value().isPresent()) {
            return cached.value();
        }
        log.info("PRODUCT_DB_LOAD id={}", id);
        var result = productService.findById(id)
                .map(ProductResponse::from);

        if (cached.canPopulate()) {
            result.ifPresent(cache::put);
        }
        return result;
    }
}
