package com.koda.kodastore.product.controllers;

import java.net.URI;

import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.UriComponentsBuilder;

import com.koda.kodastore.product.dtos.ProductPageResponse;
import com.koda.kodastore.product.dtos.ProductResponse;
import com.koda.kodastore.product.dtos.SaveProductRequest;
import com.koda.kodastore.product.exception.ProductNotFoundException;
import com.koda.kodastore.product.services.ProductDetailService;
import com.koda.kodastore.product.services.ProductService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.RequiredArgsConstructor;

// @CrossOrigin(origins = "http://localhost:5173")
@Tag(name = "Product", description = "Product Management API")
@RestController
@RequestMapping("/api/v1/products")
@RequiredArgsConstructor
public class ProductController {
        private final ProductService service;
        private final ProductDetailService detailService;

        @Operation(summary = "Get Product by ID", description = "Info Product by ID")
        @ApiResponses({
                        @ApiResponse(responseCode = "200", description = "Product found"),
                        @ApiResponse(responseCode = "400", description = "Invalid product ID", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
                        @ApiResponse(responseCode = "404", description = "Product not found", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
        })
        @GetMapping("/{id}")
        public ResponseEntity<ProductResponse> findById(
                        @PathVariable long id) {
                // var product = service.findById(id);
                if (id <= 0) {
                        return ResponseEntity.badRequest().build();
                }

                // return ResponseEntity.of(
                // service.findById(id)
                // .map(ProductResponse::from));
                return ResponseEntity.of(detailService.findById(id));
        }

        @GetMapping()
        public ResponseEntity<ProductPageResponse> findPage(
                        @RequestParam(name = "afterId", defaultValue = "0") @PositiveOrZero long afterId,
                        @RequestParam(name = "size", defaultValue = "10") @Min(1) @Max(100) int size) {
                var page = service.findPage(afterId, size);
                var response = ProductPageResponse.from(page);

                return ResponseEntity.ok(response);
        }

        @PostMapping
        public ResponseEntity<ProductResponse> create(
                        @Valid @RequestBody SaveProductRequest request) {
                var product = service.create(
                                request.name(),
                                request.price(),
                                request.stock());
                URI location = UriComponentsBuilder
                                .fromPath("/api/v1/products/{id}")
                                .buildAndExpand(product.getId())
                                .toUri();
                return ResponseEntity.created(location)
                                .body(ProductResponse.from(product));
        }

        // UPDATE
        @PutMapping("/{id}")
        public ResponseEntity<ProductResponse> update(
                        @PathVariable("id") @Positive long id,
                        @Valid @RequestBody SaveProductRequest request) {

                return ResponseEntity.of(
                                service.update(id, request.name(), request.price(), request.stock())
                                                .map(ProductResponse::from));
        }

        @DeleteMapping("/{id}")
        public ResponseEntity<Void> delete(
                        @PathVariable("id") @Positive long id) {
                if (!service.deleteById(id))
                        throw new ProductNotFoundException(id);
                return ResponseEntity.noContent().build();
        }

        // @ExceptionHandler(ProductRuleViolationException.class)
        // public ResponseEntity<Map<String, String>>
        // handleBusinessRule(ProductRuleViolationException e) {
        // return ResponseEntity
        // .status(422)
        // .body(Map.of("message", e.getMessage()));
        // }
}
