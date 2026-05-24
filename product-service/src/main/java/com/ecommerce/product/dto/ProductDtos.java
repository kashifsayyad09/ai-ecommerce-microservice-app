package com.ecommerce.product.dto;

import jakarta.validation.constraints.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class ProductDtos {

    @Data @NoArgsConstructor @AllArgsConstructor @Builder
    public static class CreateProductRequest {
        @NotBlank private String name;
        @NotBlank private String sku;
        private String description;
        private String shortDescription;
        private String brand;
        @NotBlank private String category;
        private String subCategory;
        @NotNull @DecimalMin("0.01") private BigDecimal price;
        private BigDecimal discountedPrice;
        private BigDecimal costPrice;
        private String imageUrl;
        private List<String> images;
        private List<String> tags;
        private Map<String, String> specifications;
        private Double weight;
        private String dimensions;
        private Boolean isFeatured;
        private Boolean isDigital;
    }

    @Data @NoArgsConstructor @AllArgsConstructor @Builder
    public static class UpdateProductRequest {
        private String name;
        private String description;
        private String shortDescription;
        private BigDecimal price;
        private BigDecimal discountedPrice;
        private String imageUrl;
        private List<String> images;
        private List<String> tags;
        private Map<String, String> specifications;
        private String status;
        private Boolean isFeatured;
    }

    @Data @NoArgsConstructor @AllArgsConstructor @Builder
    public static class ProductResponse {
        private UUID id;
        private String name;
        private String slug;
        private String description;
        private String shortDescription;
        private String sku;
        private String brand;
        private String category;
        private String subCategory;
        private BigDecimal price;
        private BigDecimal discountedPrice;
        private BigDecimal rating;
        private Integer reviewCount;
        private String imageUrl;
        private List<String> images;
        private List<String> tags;
        private Map<String, String> specifications;
        private Double weight;
        private String dimensions;
        private String status;
        private Boolean isFeatured;
        private Boolean isDigital;
        private LocalDateTime createdAt;
        private LocalDateTime updatedAt;
    }

    @Data @NoArgsConstructor @AllArgsConstructor @Builder
    public static class ProductPageResponse {
        private List<ProductResponse> content;
        private int pageNumber;
        private int pageSize;
        private long totalElements;
        private int totalPages;
        private boolean last;
    }

    @Data @NoArgsConstructor @AllArgsConstructor @Builder
    public static class ProductSearchRequest {
        private String keyword;
        private String category;
        private String brand;
        private BigDecimal minPrice;
        private BigDecimal maxPrice;
        private Double minRating;
        private String sortBy;    // price_asc, price_desc, rating, newest
        private int page;
        private int size;
    }
}
