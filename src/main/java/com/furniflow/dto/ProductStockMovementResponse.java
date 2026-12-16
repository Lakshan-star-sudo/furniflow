
package com.furniflow.dto;

import java.time.LocalDateTime;

public record ProductStockMovementResponse(
        Long movementId,
        Long productId,
        String movementType,
        Integer quantity,
        LocalDateTime movementDate,
        String remarks
) {}
