package com.ecommerce.product.controller;

import com.ecommerce.product.dto.ProductDtos.*;
import com.ecommerce.product.service.ProductService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/products")
@RequiredArgsConstructor
public class ProductController {

    private final ProductService productService;

    @PostMapping
    public ResponseEntity<ProductResponse> createProduct(@Valid @RequestBody CreateProductRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(productService.createProduct(req));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ProductResponse> getProduct(@PathVariable UUID id) {
        return ResponseEntity.ok(productService.getProductById(id));
    }

    @GetMapping("/slug/{slug}")
    public ResponseEntity<ProductResponse> getProductBySlug(@PathVariable String slug) {
        return ResponseEntity.ok(productService.getProductBySlug(slug));
    }

    @GetMapping("/search")
    public ResponseEntity<ProductPageResponse> searchProducts(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String brand,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "rating") String sortBy) {
        ProductSearchRequest req = ProductSearchRequest.builder()
            .keyword(keyword).category(category).brand(brand)
            .page(page).size(size).sortBy(sortBy).build();
        return ResponseEntity.ok(productService.searchProducts(req));
    }

    @GetMapping("/category/{category}")
    public ResponseEntity<ProductPageResponse> getByCategory(
            @PathVariable String category,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(productService.getProductsByCategory(category, page, size));
    }

    @GetMapping("/trending")
    public ResponseEntity<List<ProductResponse>> getTrending(
            @RequestParam(defaultValue = "10") int limit) {
        return ResponseEntity.ok(productService.getTrendingProducts(limit));
    }

    @GetMapping("/featured")
    public ResponseEntity<List<ProductResponse>> getFeatured(
            @RequestParam(defaultValue = "8") int limit) {
        return ResponseEntity.ok(productService.getFeaturedProducts(limit));
    }

    @GetMapping("/{id}/similar")
    public ResponseEntity<List<ProductResponse>> getSimilar(
            @PathVariable UUID id,
            @RequestParam(defaultValue = "5") int limit) {
        return ResponseEntity.ok(productService.getSimilarProducts(id, limit));
    }

    @GetMapping("/batch")
    public ResponseEntity<List<ProductResponse>> getProductsByIds(@RequestParam List<UUID> ids) {
        return ResponseEntity.ok(productService.getProductsByIds(ids));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ProductResponse> updateProduct(
            @PathVariable UUID id, @RequestBody UpdateProductRequest req) {
        return ResponseEntity.ok(productService.updateProduct(id, req));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteProduct(@PathVariable UUID id) {
        productService.deleteProduct(id);
        return ResponseEntity.noContent().build();
    }
}
