
package com.furniflow.controller;

import com.furniflow.dto.ProductStockMovementRequest;
import com.furniflow.dto.ProductStockMovementResponse;
import com.furniflow.entity.ProductStockMovement;
import com.furniflow.service.ProductStockMovementService;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/product-stock-movements")
public class ProductStockMovementController {

    private final ProductStockMovementService movementService;

    public ProductStockMovementController(
            ProductStockMovementService movementService) {
        this.movementService = movementService;
    }

    private ProductStockMovement toEntity(
            ProductStockMovementRequest request) {

        ProductStockMovement movement = new ProductStockMovement();
        movement.setMovementType(request.movementType());
        movement.setQuantity(request.quantity());
        movement.setRemarks(request.remarks());

        return movement;
    }

    private ProductStockMovementResponse toResponse(
            ProductStockMovement movement) {

        return new ProductStockMovementResponse(
                movement.getMovementId(),
                movement.getProduct().getProductId(),
                movement.getMovementType(),
                movement.getQuantity(),
                movement.getMovementDate(),
                movement.getRemarks()
        );
    }

    @PostMapping
    public ResponseEntity<ProductStockMovementResponse> create(
            @RequestParam Long productId,
            @RequestBody ProductStockMovementRequest request) {

        if (request.remarks() == null || request.remarks().isBlank() || request.remarks().length() > 500) {
            throw new IllegalArgumentException("Enter a stock movement reason (1–500 characters)");
        }
        ProductStockMovement saved = movementService.createStockMovement(
                productId, toEntity(request));

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(toResponse(saved));
    }

    @GetMapping
    public ResponseEntity<List<ProductStockMovementResponse>> getAll() {

        return ResponseEntity.ok(
                movementService.getAllStockMovements()
                        .stream()
                        .map(this::toResponse)
                        .toList()
        );
    }

    @GetMapping("/{id}")
    public ResponseEntity<ProductStockMovementResponse> getById(
            @PathVariable Long id) {

        return ResponseEntity.ok(
                toResponse(movementService.getStockMovementById(id))
        );
    }

    @GetMapping("/product/{productId}")
    public ResponseEntity<List<ProductStockMovementResponse>> getByProduct(
            @PathVariable Long productId) {

        return ResponseEntity.ok(
                movementService.getStockMovementsByProduct(productId)
                        .stream()
                        .map(this::toResponse)
                        .toList()
        );
    }
}
