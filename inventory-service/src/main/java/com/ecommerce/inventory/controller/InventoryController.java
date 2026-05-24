package com.ecommerce.inventory.controller;

import com.ecommerce.inventory.dto.InventoryDtos.*;
import com.ecommerce.inventory.service.InventoryService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/inventory")
@RequiredArgsConstructor
public class InventoryController {

    private final InventoryService inventoryService;

    @PostMapping
    public ResponseEntity<InventoryResponse> create(@RequestBody CreateInventoryRequest req) {
        return ResponseEntity.ok(inventoryService.createInventory(req));
    }

    @GetMapping("/{productId}")
    public ResponseEntity<InventoryResponse> get(@PathVariable String productId) {
        return ResponseEntity.ok(inventoryService.getByProductId(productId));
    }

    @GetMapping("/{productId}/check")
    public ResponseEntity<StockCheckResponse> check(
            @PathVariable String productId,
            @RequestParam(defaultValue = "1") int quantity) {
        return ResponseEntity.ok(inventoryService.checkStock(productId, quantity));
    }

    @PostMapping("/{productId}/add")
    public ResponseEntity<InventoryResponse> addStock(
            @PathVariable String productId, @RequestParam int quantity) {
        return ResponseEntity.ok(inventoryService.addStock(productId, quantity));
    }

    @PostMapping("/{productId}/reserve")
    public ResponseEntity<Map<String, Object>> reserve(
            @PathVariable String productId, @RequestParam int quantity) {
        boolean success = inventoryService.reserveStock(productId, quantity);
        return ResponseEntity.ok(Map.of("success", success, "productId", productId));
    }

    @PostMapping("/{productId}/confirm-sale")
    public ResponseEntity<Void> confirmSale(
            @PathVariable String productId, @RequestParam int quantity) {
        inventoryService.confirmSale(productId, quantity);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/{productId}/release")
    public ResponseEntity<Void> release(
            @PathVariable String productId, @RequestParam int quantity) {
        inventoryService.releaseReservation(productId, quantity);
        return ResponseEntity.ok().build();
    }

    @GetMapping("/low-stock")
    public ResponseEntity<List<InventoryResponse>> getLowStock() {
        return ResponseEntity.ok(inventoryService.getLowStockItems());
    }
}
