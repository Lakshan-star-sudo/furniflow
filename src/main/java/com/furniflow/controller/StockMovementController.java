
package com.furniflow.controller;
import com.furniflow.entity.WorkOrderItem;
import com.furniflow.dto.StockMovementRequest;
import com.furniflow.dto.StockMovementResponse;
import com.furniflow.entity.StockMovement;

import com.furniflow.service.StockMovementService;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/stock-movements")
public class StockMovementController {

    private final StockMovementService stockMovementService;

    public StockMovementController(
            StockMovementService stockMovementService) {
        this.stockMovementService = stockMovementService;
    }

   

private StockMovement toEntity(StockMovementRequest request) {

    StockMovement movement = new StockMovement();

    movement.setMovementType(request.movementType());
    movement.setQuantity(request.quantity());
    movement.setRemarks(request.remarks());

    if (request.workOrderItemId() != null) {
        WorkOrderItem item = new WorkOrderItem();
        item.setWorkOrderItemId(request.workOrderItemId());
        movement.setWorkOrderItem(item);
    }

    return movement;
}



    
private StockMovementResponse toResponse(StockMovement movement) {
    return new StockMovementResponse(
            movement.getMovementId(),
            movement.getMaterial().getMaterialId(),
            movement.getMovementType(),
            movement.getQuantity(),
            movement.getMovementDate(),
            movement.getRemarks(),
            movement.getWorkOrderItem() != null
                    ? movement.getWorkOrderItem().getWorkOrderItemId()
                    : null
    );
}

    

    @PostMapping
    public ResponseEntity<StockMovementResponse> create(
            @RequestParam Long materialId,
            @RequestBody StockMovementRequest request) {

        StockMovement saved = stockMovementService.createStockMovement(
                materialId, toEntity(request));

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(toResponse(saved));
    }

    @GetMapping
    public ResponseEntity<List<StockMovementResponse>> getAll() {
        return ResponseEntity.ok(
                stockMovementService.getAllStockMovements()
                        .stream()
                        .map(this::toResponse)
                        .toList()
        );
    }

    @GetMapping("/{id}")
    public ResponseEntity<StockMovementResponse> getById(
            @PathVariable Long id) {

        return ResponseEntity.ok(
                toResponse(stockMovementService.getStockMovementById(id))
        );
    }

    @GetMapping("/material/{materialId}")
    public ResponseEntity<List<StockMovementResponse>> getByMaterial(
            @PathVariable Long materialId) {

        return ResponseEntity.ok(
                stockMovementService.getStockMovementsByMaterial(materialId)
                        .stream()
                        .map(this::toResponse)
                        .toList()
        );
    }
}
