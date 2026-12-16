
package com.furniflow.dto;

import java.math.BigDecimal;

public record StockMovementRequest(
        String movementType,
        BigDecimal quantity,
        String remarks,
        Long workOrderItemId
) {
}
