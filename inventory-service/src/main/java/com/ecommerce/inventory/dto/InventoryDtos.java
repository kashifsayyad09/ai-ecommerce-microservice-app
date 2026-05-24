package com.ecommerce.inventory.dto;

import lombok.*;
import java.time.LocalDateTime;
import java.util.UUID;

public class InventoryDtos {

    @Data @NoArgsConstructor @AllArgsConstructor @Builder
    public static class CreateInventoryRequest {
        private String productId;
        private String sku;
        private Integer quantityAvailable;
        private Integer lowStockThreshold;
        private Integer reorderPoint;
        private Integer maxStockLevel;
        private String warehouseLocation;
    }

    @Data @NoArgsConstructor @AllArgsConstructor @Builder
    public static class InventoryResponse {
        private UUID id;
        private String productId;
        private String sku;
        private Integer quantityAvailable;
        private Integer quantityReserved;
        private Integer quantitySold;
        private Integer effectiveAvailable;
        private Integer lowStockThreshold;
        private Integer reorderPoint;
        private String warehouseLocation;
        private String status;
        private Boolean isLowStock;
        private LocalDateTime updatedAt;
    }

    @Data @NoArgsConstructor @AllArgsConstructor @Builder
    public static class StockCheckResponse {
        private String productId;
        private Integer available;
        private Integer requested;
        private Boolean inStock;
        private String status;
    }
}
