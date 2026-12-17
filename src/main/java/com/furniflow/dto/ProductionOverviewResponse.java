package com.furniflow.dto;

import java.time.LocalDate;
import java.util.List;

/** Read-only production tree. No entity or password serialization. */
public record ProductionOverviewResponse(
    List<WorkOrderView> workOrders
) {
    public record WorkOrderView(
        Long workOrderId, Long orderId, String customerName,
        LocalDate plannedCompletionDate, String status, boolean managedRouting,
        List<WorkItemView> items
    ) {}
    public record WorkItemView(
        Long workOrderItemId, Long productId, String productName,
        Integer quantity, String status, List<JobView> jobs
    ) {}
    public record JobView(
        Long jobId, String name, String status,
        LocalDate startDate, List<StageView> stages
    ) {}
    public record StageView(
        Long stageId, String name, String status,
        String remarks, LocalDate startDate,
        List<InspectionView> inspections
    ) {}
    public record InspectionView(
        Long qualityCheckId, String result, String remarks, LocalDate checkDate
    ) {}
}
