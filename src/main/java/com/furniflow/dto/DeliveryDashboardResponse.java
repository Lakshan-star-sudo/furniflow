
package com.furniflow.dto;

import java.util.Map;

public record DeliveryDashboardResponse(
        Long totalDeliveries,
        Map<String, Long> deliveriesByStatus
) {}
