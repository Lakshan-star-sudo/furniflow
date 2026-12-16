
package com.furniflow.service;

import com.furniflow.entity.ProductStockMovement;
import java.util.List;

public interface ProductStockMovementService {

    ProductStockMovement createStockMovement(
            Long productId,
            ProductStockMovement stockMovement);

    List<ProductStockMovement> getAllStockMovements();

    ProductStockMovement getStockMovementById(Long movementId);

    List<ProductStockMovement> getStockMovementsByProduct(
            Long productId);
}
