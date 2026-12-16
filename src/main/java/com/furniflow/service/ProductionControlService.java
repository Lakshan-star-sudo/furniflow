package com.furniflow.service;
import com.furniflow.entity.*;
import com.furniflow.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDate;
import java.util.*;
@Service
public class ProductionControlService {
    private final WorkOrderRepository workOrders;private final WorkOrderItemRepository items;private final JobRepository jobs;private final ProductionStageRepository stages;private final MaterialIssueRepository issues;private final QualityCheckRepository checks;private final QualityReworkRepository reworks;private final FinishedGoodsReceiptRepository receipts;private final FinalInspectionHandoffService handoff;private final OrderLifecycleService lifecycle;private final FinishedGoodsReleaseService release;private final LocationInventoryService inventory;
    public ProductionControlService(WorkOrderRepository workOrders,WorkOrderItemRepository items,JobRepository jobs,ProductionStageRepository stages,MaterialIssueRepository issues,QualityCheckRepository checks,QualityReworkRepository reworks,FinishedGoodsReceiptRepository receipts,FinalInspectionHandoffService handoff,OrderLifecycleService lifecycle,FinishedGoodsReleaseService release,LocationInventoryService inventory){this.inventory=inventory;this.workOrders=workOrders;this.items=items;this.jobs=jobs;this.stages=stages;this.issues=issues;this.checks=checks;this.reworks=reworks;this.receipts=receipts;this.handoff=handoff;this.lifecycle=lifecycle;this.release=release;}
    public record Progress(Long stageId,String status,boolean readyForQa,String message){}
    public static void requireSequence(List<ProductionStage> ordered,ProductionStage target,String action){
        if(!Set.of("START","COMPLETE").contains(Objects.toString(action,"")))throw new IllegalArgumentException("Use START or COMPLETE");
        var next=ordered.stream().filter(s->!"COMPLETED".equals(s.getStatus())).findFirst().orElseThrow(()->new IllegalArgumentException("All operations already completed"));
        if(!Objects.equals(next.getStageId(),target.getStageId()))throw new IllegalArgumentException("Complete earlier operations first");
        if(!("START".equals(action)?"PENDING":"IN_PROGRESS").equals(target.getStatus()))throw new IllegalArgumentException("Invalid operation transition");
    }
    @Transactional(isolation=org.springframework.transaction.annotation.Isolation.READ_COMMITTED)
    public Progress progress(Long stageId,String action,String notes){
        var order=lifecycle.lock(stages.findOrderIdForStage(stageId).orElseThrow(()->new IllegalArgumentException("Operation not found")));
        var candidate=stages.findById(stageId).orElseThrow(()->new IllegalArgumentException("Operation not found"));
        var candidateItem=candidate.getJob().getWorkOrderItem();var candidateWork=candidateItem.getWorkOrder();

        var work=workOrders.findByIdForUpdate(candidateWork.getWorkOrderId()).orElseThrow();
        var item=items.findByIdForQualityHandoff(candidateItem.getWorkOrderItemId()).orElseThrow();
        if(!work.isManagedRouting())throw new IllegalArgumentException("Legacy work order: use existing administrative production records");
        if(!"IN_PRODUCTION".equals(order.getStatus())||!Set.of("PENDING","IN_PROGRESS").contains(work.getStatus()))throw new IllegalArgumentException("Work order is not active");
        if(!issues.existsByWorkOrderWorkOrderId(work.getWorkOrderId()))throw new IllegalArgumentException("Issue raw materials before starting production");
        if(receipts.existsByWorkOrderItem_WorkOrderItemId(item.getWorkOrderItemId())||checks.countFinalChecklistInspections(item.getWorkOrderItemId())>0)throw new IllegalArgumentException("Production locked after final inspection or receipt");
        var workJobs=jobs.findByWorkOrderItem_WorkOrderItemId(item.getWorkOrderItemId());
        if(workJobs.size()!=1)throw new IllegalArgumentException("Managed routing requires exactly one manufacturing job");
        var job=workJobs.get(0);
        var ordered=stages.findByJob_JobId(job.getJobId()).stream().filter(s->!FinalQualityRules.isFinal(s.getStageName())).sorted(Comparator.comparing(ProductionStage::getStageId)).map(s->stages.findByIdForInspection(s.getStageId()).orElseThrow()).toList();
        var target=ordered.stream().filter(s->Objects.equals(s.getStageId(),stageId)).findFirst().orElseThrow(()->new IllegalArgumentException("Final QA is not a manufacturing operation"));
        requireSequence(ordered,target,action);FinalQualityRules.requireIntermediateClear(ordered,checks,reworks);
        var today=LocalDate.now();
        if(notes!=null&&notes.strip().length()>255)throw new IllegalArgumentException("Notes must not exceed 255 characters");
        if("START".equals(action)){target.setStatus("IN_PROGRESS");target.setStartDate(today);target.setEndDate(null);if("PENDING".equals(job.getStatus()))job.setStartDate(today);}
        else {if(target.getStartDate()==null||target.getStartDate().isAfter(today))throw new IllegalArgumentException("Operation start date is missing or in the future");target.setStatus("COMPLETED");target.setEndDate(today);}
        if(notes!=null&&!notes.isBlank())target.setRemarks(notes.strip());stages.saveAndFlush(target);
        boolean all=ordered.stream().allMatch(s->"COMPLETED".equals(s.getStatus()));
        job.setStatus(all?"COMPLETED":"IN_PROGRESS");job.setEndDate(all?today:null);jobs.saveAndFlush(job);
        item.setStatus(all?"COMPLETED":"IN_PROGRESS");items.saveAndFlush(item);
        work.setStatus("IN_PROGRESS");workOrders.save(work);
        if(all)handoff.prepare(item.getWorkOrderItemId());
        return new Progress(stageId,target.getStatus(),all,all?"Manufacturing complete; sent to final QA":"Operation updated");
    }
    @Transactional(isolation=org.springframework.transaction.annotation.Isolation.READ_COMMITTED)
    public FinishedGoodsReleaseService.ReceiptResult receive(Long id){
        var order=lifecycle.lock(items.findOrderIdForItem(id).orElseThrow(()->new IllegalArgumentException("Work item not found")));
        var item=items.findById(id).orElseThrow(()->new IllegalArgumentException("Work item not found"));
        workOrders.findByIdForUpdate(item.getWorkOrder().getWorkOrderId()).orElseThrow();
        if(!OrderLifecycleService.confirmed(order)||"IN_TRANSIT".equals(order.getStatus()))throw new IllegalArgumentException("Order is not eligible for manufacturing receipt");
        var result=release.release(id);inventory.reserveReceipt(order,result.productId(),result.unitsReceived());lifecycle.afterReceipt(order);return result;
    }
}
