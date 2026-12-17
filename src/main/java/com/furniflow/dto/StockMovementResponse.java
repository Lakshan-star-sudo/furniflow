
package com.furniflow.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record StockMovementResponse(
        Long movementId,
        Long materialId,
        String movementType,
        BigDecimal quantity,
        LocalDateTime movementDate,
        String remarks,
        Long workOrderItemId
) {}
