
package com.furniflow.dto;

import java.util.Map;

public record ProductionDashboardResponse(
        Long totalWorkOrders,
        Map<String, Long> workOrdersByStatus,
        Long totalJobs,
        Map<String, Long> jobsByStatus,
        Long totalQualityChecks,
        Map<String, Long> qualityChecksByResult
) {
}
