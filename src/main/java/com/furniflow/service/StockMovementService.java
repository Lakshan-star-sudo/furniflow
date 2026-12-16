
package com.furniflow.service;

import com.furniflow.entity.StockMovement;
import java.util.List;

public interface StockMovementService {

    StockMovement createStockMovement(
            Long materialId,
            StockMovement stockMovement);

    List<StockMovement> getAllStockMovements();

    StockMovement getStockMovementById(Long movementId);

    List<StockMovement> getStockMovementsByMaterial(
            Long materialId);
}
