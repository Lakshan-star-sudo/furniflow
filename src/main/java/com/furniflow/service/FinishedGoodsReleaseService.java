package com.furniflow.service;

import com.furniflow.entity.*;
import com.furniflow.exception.ResourceNotFoundException;
import com.furniflow.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.core.context.SecurityContextHolder;
import java.time.LocalDateTime;
import java.util.*;
import com.furniflow.repository.QualityReworkRepository;

@Service
public class FinishedGoodsReleaseService {
    private final WorkOrderItemRepository workItems;
    private final JobRepository jobs;
    private final ProductionStageRepository stages;
    private final QualityCheckRepository checks;
    private final FinishedGoodsReceiptRepository receipts;
    private final ProductStockMovementService movements;
    private final QualityReworkRepository reworks;

    public FinishedGoodsReleaseService(WorkOrderItemRepository workItems, JobRepository jobs,
       ProductionStageRepository stages, QualityCheckRepository checks,
       FinishedGoodsReceiptRepository receipts, ProductStockMovementService movements, QualityReworkRepository reworks) {
       this.workItems=workItems; this.jobs=jobs; this.stages=stages;
       this.checks=checks; this.receipts=receipts; this.movements=movements; this.reworks=reworks;
    }
    public record ReceiptResult(Long receiptId, Long workOrderItemId, Long productId,
                                int unitsReceived, Long movementId, LocalDateTime receivedAt) {}

    @Transactional(isolation = org.springframework.transaction.annotation.Isolation.READ_COMMITTED)
    public ReceiptResult release(Long workItemId) {
        WorkOrderItem wi=workItems.findByIdForQualityHandoff(workItemId).orElseThrow(() ->
            new ResourceNotFoundException("Work order item not found"));
        if (receipts.existsByWorkOrderItem_WorkOrderItemId(workItemId))
            throw new IllegalArgumentException("This work-order item has already been received into finished stock");
        if (!"COMPLETED".equals(wi.getStatus()))
            throw new IllegalArgumentException("Work-order item must be COMPLETED before stock receipt");
        if (wi.getQuantity()==null || wi.getQuantity()<=0)
            throw new IllegalArgumentException("Invalid finished quantity");
        Product product=wi.getOrderProduct().getProduct();
        if(product.getProductType()!=ProductType.MANUFACTURED)
            throw new IllegalArgumentException("Only manufactured products are received from production");
        var all=FinalQualityRules.completedManufacturing(wi,jobs,stages);
        // Share the stage locks with the inspection/rework workflow; the unique receipt remains a final duplicate guard.
        var locked = new ArrayList<ProductionStage>();
        for (var step : all.stream().sorted(Comparator.comparing(ProductionStage::getStageId)).toList()) {
            locked.add(stages.findByIdForInspection(step.getStageId()).orElseThrow(() -> new ResourceNotFoundException("Production stage not found")));
        }
        if (receipts.existsByWorkOrderItem_WorkOrderItemId(workItemId))
            throw new IllegalArgumentException("This work-order item has already been received into finished stock");
        boolean finalPassed=false;
        for(var stage:locked){
            if(!"COMPLETED".equals(stage.getStatus()))
                throw new IllegalArgumentException("All manufacturing stages must be completed");
            var latest=FinalQualityRules.latest(checks.findByProductionStage_StageId(stage.getStageId()));
            if(latest != null && !"PASSED".equals(latest.getResult()))
                throw new IllegalArgumentException("Every inspected production stage must have its latest inspection PASSED");
            if(reworks.findByStage_StageIdOrderByReworkIdDesc(stage.getStageId()).stream()
                .anyMatch(task -> !"COMPLETED".equals(task.getStatus())))
                throw new IllegalArgumentException("Complete all pending quality rework before finished-goods receipt");
            if(FinalQualityRules.isFinal(stage.getStageName())){
                if(latest==null || !"PASSED".equals(latest.getResult()))
                    throw new IllegalArgumentException("Final quality inspection must be PASSED");
                finalPassed=true;
            }
        }
        if(!finalPassed) throw new IllegalArgumentException("Final product inspection must be PASSED before stock receipt");
        ProductStockMovement movement=new ProductStockMovement();
        movement.setMovementType("STOCK_IN"); movement.setQuantity(wi.getQuantity());
        movement.setRemarks("Production release: work-order item #"+workItemId);
        var posted=movements.createStockMovement(product.getProductId(),movement);
        FinishedGoodsReceipt receipt=new FinishedGoodsReceipt();
        receipt.setWorkOrderItem(wi); receipt.setMovement(posted);
        receipt.setReceivedAt(LocalDateTime.now());
        var auth=SecurityContextHolder.getContext().getAuthentication();
        receipt.setReceivedBy(auth==null?"system":auth.getName());
        receipts.saveAndFlush(receipt);
        return new ReceiptResult(receipt.getReceiptId(),workItemId,product.getProductId(),
            wi.getQuantity(),posted.getMovementId(),receipt.getReceivedAt());
    }
}
