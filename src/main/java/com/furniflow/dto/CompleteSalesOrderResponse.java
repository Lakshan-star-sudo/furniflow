package com.furniflow.dto;

import java.math.BigDecimal;
import java.util.List;

public record CompleteSalesOrderResponse(
    Long orderId, String customerName, String status, BigDecimal totalAmount,
    Long quotationId, List<Line> items
) {
    public record Line(Long orderProductId, Long productId, String productName,
                       Integer quantity, BigDecimal unitPrice, BigDecimal lineTotal) {}
}
