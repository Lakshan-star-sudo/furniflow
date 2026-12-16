
package com.furniflow.dto;

public record ProductStockMovementRequest(
        String movementType,
        Integer quantity,
        String remarks
) {}
