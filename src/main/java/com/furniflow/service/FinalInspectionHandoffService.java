package com.furniflow.service;

import com.furniflow.entity.*;
import com.furniflow.repository.*;
import com.furniflow.exception.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDate;
import java.util.*;

@Service
public class FinalInspectionHandoffService {
    private final WorkOrderItemRepository items;
    private final JobRepository jobs;
    private final ProductionStageRepository stages;
    private final QualityCheckRepository checks;
    private final QualityReworkRepository reworks;
    private final FinishedGoodsReceiptRepository receipts;
    public FinalInspectionHandoffService(WorkOrderItemRepository items, JobRepository jobs, ProductionStageRepository stages,
        QualityCheckRepository checks, QualityReworkRepository reworks, FinishedGoodsReceiptRepository receipts) {
        this.items=items; this.jobs=jobs; this.stages=stages; this.checks=checks; this.reworks=reworks; this.receipts=receipts;
    }
    @Transactional(isolation = org.springframework.transaction.annotation.Isolation.READ_COMMITTED)
    public List<Long> prepare(Long id) {
        var item=items.findByIdForQualityHandoff(id).orElseThrow(() -> new ResourceNotFoundException("Work order item not found"));
        if(receipts.existsByWorkOrderItem_WorkOrderItemId(id)) throw new IllegalArgumentException("Furniture already received into stock");
        var all=FinalQualityRules.completedManufacturing(item,jobs,stages);
        FinalQualityRules.requireIntermediateClear(all,checks,reworks);
        var finals=all.stream().filter(s -> FinalQualityRules.isFinal(s.getStageName())).toList();
        if(finals.isEmpty()) {
            var last=all.stream().max(Comparator.comparing(ProductionStage::getStageId)).orElseThrow();
            var marker=new ProductionStage(); marker.setJob(last.getJob()); marker.setStageName("Final Inspection");
            marker.setStatus("COMPLETED"); marker.setStartDate(LocalDate.now()); marker.setEndDate(LocalDate.now());
            marker.setRemarks("Production handoff; independent QA result is recorded separately.");
            return List.of(stages.saveAndFlush(marker).getStageId());
        }
        var ids=new ArrayList<Long>();
        for(var finalStage:finals) {
            var marker=stages.findByIdForInspection(finalStage.getStageId()).orElseThrow();
            if(!"COMPLETED".equals(marker.getStatus())) {
                if(!checks.findByProductionStage_StageId(marker.getStageId()).isEmpty()) throw new IllegalArgumentException("Existing inspection marker has inconsistent status");
                marker.setStatus("COMPLETED");
                if(marker.getStartDate()==null) marker.setStartDate(LocalDate.now());
                if(marker.getStartDate().isAfter(LocalDate.now())) throw new IllegalArgumentException("Final marker start date is in the future");
                marker.setEndDate(LocalDate.now()); stages.save(marker);
            }
            ids.add(marker.getStageId());
        }
        return ids;
    }
}
