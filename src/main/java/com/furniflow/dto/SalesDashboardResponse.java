
package com.furniflow.dto;

import java.math.BigDecimal;
import java.util.Map;

public record SalesDashboardResponse(
        Long totalOrders,
        BigDecimal totalOrderValue,
        Map<String, Long> ordersByStatus
) {}
