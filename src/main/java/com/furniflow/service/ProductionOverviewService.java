package com.furniflow.service;

import com.furniflow.dto.ProductionOverviewResponse;
import com.furniflow.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
public class ProductionOverviewService {
    private final WorkOrderRepository workOrders;
    private final WorkOrderItemRepository items;
    private final JobRepository jobs;
    private final ProductionStageRepository stages;
    private final QualityCheckRepository checks;

    public ProductionOverviewService(WorkOrderRepository workOrders,
        WorkOrderItemRepository items, JobRepository jobs,
        ProductionStageRepository stages, QualityCheckRepository checks) {
        this.workOrders=workOrders; this.items=items;
        this.jobs=jobs; this.stages=stages; this.checks=checks;
    }

    @Transactional(readOnly=true)
    public ProductionOverviewResponse overview() {
        var list = workOrders.findAll().stream().map(w ->
            new ProductionOverviewResponse.WorkOrderView(
                w.getWorkOrderId(), w.getOrder().getOrderId(),
                w.getOrder().getCustomer().getName(), w.getPlannedCompletionDate(),
                w.getStatus(), w.isManagedRouting(), items.findByWorkOrder_WorkOrderId(w.getWorkOrderId()).stream().map(i ->
                    new ProductionOverviewResponse.WorkItemView(
                        i.getWorkOrderItemId(), i.getOrderProduct().getProduct().getProductId(),
                        i.getOrderProduct().getProduct().getProductName(),
                        i.getQuantity(), i.getStatus(),
                        jobs.findByWorkOrderItem_WorkOrderItemId(i.getWorkOrderItemId()).stream().map(j ->
                            new ProductionOverviewResponse.JobView(
                                j.getJobId(), j.getJobName(), j.getStatus(),
                                j.getStartDate(), stages.findByJob_JobId(j.getJobId()).stream().sorted(java.util.Comparator.comparing(com.furniflow.entity.ProductionStage::getStageId)).map(s ->
                                    new ProductionOverviewResponse.StageView(
                                        s.getStageId(), s.getStageName(), s.getStatus(),
                                        s.getRemarks(), s.getStartDate(),
                                        checks.findByProductionStage_StageId(s.getStageId()).stream().map(q ->
                                            new ProductionOverviewResponse.InspectionView(
                                                q.getQualityCheckId(), q.getResult(),
                                                q.getRemarks(), q.getCheckDate()
                                            )
                                        ).toList()
                                    )
                                ).toList()
                            )
                        ).toList()
                    )
                ).toList()
            )
        ).toList();
        return new ProductionOverviewResponse(list);
    }
}
