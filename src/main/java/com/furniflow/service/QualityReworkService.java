package com.furniflow.service;

import com.furniflow.entity.*;
import com.furniflow.exception.ResourceNotFoundException;
import com.furniflow.repository.*;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class QualityReworkService {
    private final QualityReworkRepository reworks;
    private final ProductionStageRepository stages;
    private final QualityCheckRepository checks;
    private final FinishedGoodsReceiptRepository receipts;

    public QualityReworkService(QualityReworkRepository reworks, ProductionStageRepository stages,
                                QualityCheckRepository checks, FinishedGoodsReceiptRepository receipts) {
        this.reworks = reworks; this.stages = stages; this.checks = checks; this.receipts = receipts;
    }
    @Transactional(readOnly = true)
    public List<QualityRework> list() { return reworks.findAll(); }
    @Transactional(readOnly = true)
    public List<QualityRework> forStage(Long stageId) {
        if (!stages.existsById(stageId)) throw new ResourceNotFoundException("Production stage not found");
        return reworks.findByStage_StageIdOrderByReworkIdDesc(stageId);
    }
    /** Admin-only migration of legacy inspections: never modify original QC history. */
    @Transactional
    public int recoverLegacyFailures() {
        var latestByStage = new java.util.HashMap<Long, QualityCheck>();
        for (QualityCheck check : checks.findAll()) {
            Long stageId = check.getProductionStage().getStageId();
            QualityCheck earlier = latestByStage.get(stageId);
            if (earlier == null || check.getQualityCheckId() > earlier.getQualityCheckId())
                latestByStage.put(stageId, check);
        }
        int created = 0;
        for (QualityCheck failed : latestByStage.values()) {
            if (!"FAILED".equals(failed.getResult())) continue;
            if (reworks.findByFailedCheck_QualityCheckId(failed.getQualityCheckId()).isPresent()) continue;
            ProductionStage stage = failed.getProductionStage();
            if (!"COMPLETED".equals(stage.getStatus())) continue;
            if (receipts.existsByWorkOrderItem_WorkOrderItemId(stage.getJob().getWorkOrderItem().getWorkOrderItemId()))
                continue;
            QualityRework task = new QualityRework();
            task.setStage(stage); task.setFailedCheck(failed); task.setStatus("OPEN");
            task.setCorrectiveAction(failed.getRemarks() == null || failed.getRemarks().isBlank()
                ? "Review legacy failed inspection and document correction" : failed.getRemarks().trim());
            task.setCreatedAt(LocalDateTime.now());
            reworks.save(task); created++;
        }
        return created;
    }
    @Transactional(isolation = org.springframework.transaction.annotation.Isolation.READ_COMMITTED)
    public QualityRework complete(Long reworkId, String notes) {
        if (notes == null || notes.isBlank()) throw new IllegalArgumentException("Completion notes are required");
        QualityRework candidate = reworks.findById(reworkId).orElseThrow(() -> new ResourceNotFoundException("Rework task not found"));
        ProductionStage stage = stages.findByIdForInspection(candidate.getStage().getStageId())
            .orElseThrow(() -> new ResourceNotFoundException("Production stage not found"));
        QualityRework rework = reworks.findById(reworkId).orElseThrow(() -> new ResourceNotFoundException("Rework task not found"));
        if (!"OPEN".equals(rework.getStatus())) throw new IllegalArgumentException("Rework task is already completed");
        if (!"COMPLETED".equals(stage.getStatus())) throw new IllegalArgumentException("Production stage must remain COMPLETED");
        Long workItemId = stage.getJob().getWorkOrderItem().getWorkOrderItemId();
        if (receipts.existsByWorkOrderItem_WorkOrderItemId(workItemId))
            throw new IllegalArgumentException("Finished goods have already been received; rework cannot be changed");
        var history = checks.findByProductionStage_StageId(stage.getStageId());
        var latest = history.stream().max(java.util.Comparator.comparing(QualityCheck::getQualityCheckId)).orElse(null);
        if (latest == null || !latest.getQualityCheckId().equals(rework.getFailedCheck().getQualityCheckId()))
            throw new IllegalArgumentException("Rework is not associated with the latest failed inspection");
        rework.setStatus("COMPLETED");
        rework.setCompletionNotes(notes.trim());
        rework.setCompletedAt(LocalDateTime.now());
        var auth = SecurityContextHolder.getContext().getAuthentication();
        rework.setCompletedBy(auth == null ? "system" : auth.getName());
        return reworks.save(rework);
    }
}
