package com.ecommerce.inventory.service;

import com.ecommerce.inventory.dto.InventoryDtos.*;
import com.ecommerce.inventory.events.InventoryEventPublisher;
import com.ecommerce.inventory.model.Inventory;
import com.ecommerce.inventory.repository.InventoryRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service @Slf4j @RequiredArgsConstructor
public class InventoryService {

    private final InventoryRepository inventoryRepository;
    private final InventoryEventPublisher eventPublisher;

    @Transactional
    public InventoryResponse createInventory(CreateInventoryRequest req) {
        Inventory inv = Inventory.builder()
            .productId(req.getProductId())
            .sku(req.getSku())
            .quantityAvailable(req.getQuantityAvailable())
            .lowStockThreshold(req.getLowStockThreshold() != null ? req.getLowStockThreshold() : 10)
            .reorderPoint(req.getReorderPoint() != null ? req.getReorderPoint() : 20)
            .maxStockLevel(req.getMaxStockLevel() != null ? req.getMaxStockLevel() : 1000)
            .warehouseLocation(req.getWarehouseLocation())
            .build();
        updateStatus(inv);
        return toResponse(inventoryRepository.save(inv));
    }

    public StockCheckResponse checkStock(String productId, int requestedQty) {
        return inventoryRepository.findByProductId(productId)
            .map(inv -> StockCheckResponse.builder()
                .productId(productId)
                .available(inv.getEffectiveAvailable())
                .requested(requestedQty)
                .inStock(inv.getEffectiveAvailable() >= requestedQty)
                .status(inv.getStatus().name())
                .build())
            .orElse(StockCheckResponse.builder()
                .productId(productId).available(0)
                .requested(requestedQty).inStock(false)
                .status("NOT_FOUND").build());
    }

    @Transactional
    public InventoryResponse addStock(String productId, int quantity) {
        Inventory inv = inventoryRepository.findByProductId(productId)
            .orElseThrow(() -> new RuntimeException("Inventory not found for: " + productId));
        inv.setQuantityAvailable(inv.getQuantityAvailable() + quantity);
        updateStatus(inv);
        Inventory saved = inventoryRepository.save(inv);
        if (!saved.isLowStock()) {
            eventPublisher.publishStockRestored(saved);
        }
        return toResponse(saved);
    }

    @Transactional
    public boolean reserveStock(String productId, int quantity) {
        int updated = inventoryRepository.reserveStock(productId, quantity);
        if (updated > 0) {
            inventoryRepository.findByProductId(productId).ifPresent(inv -> {
                updateStatus(inv);
                inventoryRepository.save(inv);
                if (inv.isLowStock()) {
                    eventPublisher.publishLowStock(inv);
                }
            });
            return true;
        }
        log.warn("Failed to reserve {} units of product: {}", quantity, productId);
        return false;
    }

    @Transactional
    public void confirmSale(String productId, int quantity) {
        inventoryRepository.confirmSale(productId, quantity);
    }

    @Transactional
    public void releaseReservation(String productId, int quantity) {
        inventoryRepository.releaseReservation(productId, quantity);
        inventoryRepository.findByProductId(productId).ifPresent(inv -> {
            updateStatus(inv);
            inventoryRepository.save(inv);
        });
    }

    public List<InventoryResponse> getLowStockItems() {
        return inventoryRepository.findLowStockItems()
            .stream().map(this::toResponse).collect(Collectors.toList());
    }

    public InventoryResponse getByProductId(String productId) {
        return inventoryRepository.findByProductId(productId)
            .map(this::toResponse)
            .orElseThrow(() -> new RuntimeException("Inventory not found: " + productId));
    }

    private void updateStatus(Inventory inv) {
        if (inv.isOutOfStock())    inv.setStatus(Inventory.InventoryStatus.OUT_OF_STOCK);
        else if (inv.isLowStock()) inv.setStatus(Inventory.InventoryStatus.LOW_STOCK);
        else                       inv.setStatus(Inventory.InventoryStatus.IN_STOCK);
    }

    private InventoryResponse toResponse(Inventory i) {
        return InventoryResponse.builder()
            .id(i.getId()).productId(i.getProductId()).sku(i.getSku())
            .quantityAvailable(i.getQuantityAvailable())
            .quantityReserved(i.getQuantityReserved())
            .quantitySold(i.getQuantitySold())
            .effectiveAvailable(i.getEffectiveAvailable())
            .lowStockThreshold(i.getLowStockThreshold())
            .reorderPoint(i.getReorderPoint())
            .warehouseLocation(i.getWarehouseLocation())
            .status(i.getStatus().name())
            .isLowStock(i.isLowStock())
            .updatedAt(i.getUpdatedAt())
            .build();
    }
}
