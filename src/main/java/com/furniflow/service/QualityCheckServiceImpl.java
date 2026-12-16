
package com.furniflow.service;

import com.furniflow.entity.ProductionStage;
import com.furniflow.entity.QualityCheck;
import com.furniflow.entity.QualityRework;
import com.furniflow.repository.QualityReworkRepository;
import com.furniflow.repository.FinishedGoodsReceiptRepository;
import java.time.LocalDateTime;
import java.util.Comparator;
import com.furniflow.exception.ResourceNotFoundException;
import com.furniflow.repository.ProductionStageRepository;
import com.furniflow.repository.QualityCheckRepository;

import org.springframework.stereotype.Service;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

@Service
public class QualityCheckServiceImpl
        implements QualityCheckService {

    private static final Set<String> VALID_RESULTS =
            Set.of("PASSED", "FAILED");

    private final QualityCheckRepository qualityCheckRepository;
    private final ProductionStageRepository stageRepository;
    private final QualityReworkRepository reworks;
    private final FinishedGoodsReceiptRepository receipts;
    private final com.furniflow.repository.JobRepository jobs;
    private final com.furniflow.repository.WorkOrderItemRepository items;

    public QualityCheckServiceImpl(
            QualityCheckRepository qualityCheckRepository,
            ProductionStageRepository stageRepository, QualityReworkRepository reworks, FinishedGoodsReceiptRepository receipts, com.furniflow.repository.JobRepository jobs, com.furniflow.repository.WorkOrderItemRepository items) {

        this.qualityCheckRepository = qualityCheckRepository;
        this.stageRepository = stageRepository;
        this.reworks = reworks;
        this.receipts = receipts;
        this.jobs = jobs;
        this.items = items;
    }

    private QualityCheck findQualityCheck(Long id) {
        return qualityCheckRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Quality check not found with ID: " + id));
    }

    private void validateResult(String result, String remarks) {

        if (result == null || !VALID_RESULTS.contains(result)) {
            throw new IllegalArgumentException(
                    "Result must be PASSED or FAILED");
        }

        if ("FAILED".equals(result) &&
                (remarks == null || remarks.isBlank())) {
            throw new IllegalArgumentException(
                    "Remarks are required for a failed quality check");
        }
    }

    @Override
    @Transactional(isolation = org.springframework.transaction.annotation.Isolation.READ_COMMITTED)
    public QualityCheck createQualityCheck(
            Long stageId, QualityCheck qualityCheck) {

        var candidate = stageRepository.findById(stageId).orElseThrow(() -> new ResourceNotFoundException("Production stage not found with ID: " + stageId));
        items.findByIdForQualityHandoff(candidate.getJob().getWorkOrderItem().getWorkOrderItemId())
            .orElseThrow(() -> new ResourceNotFoundException("Work order item not found"));
        ProductionStage stage = stageRepository.findByIdForInspection(stageId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Production stage not found with ID: " + stageId));

        if (!"COMPLETED".equals(stage.getStatus())) {
            throw new IllegalArgumentException(
                    "Production stage must be COMPLETED before quality check");
        }

        validateResult(
                qualityCheck.getResult(),
                qualityCheck.getRemarks());

        if (qualityCheck.getCheckDate() == null) {
            qualityCheck.setCheckDate(LocalDate.now());
        }

        if (qualityCheck.getCheckDate().isAfter(LocalDate.now())) {
            throw new IllegalArgumentException(
                    "Quality check date cannot be in the future");
        }

        if (receipts.existsByWorkOrderItem_WorkOrderItemId(stage.getJob().getWorkOrderItem().getWorkOrderItemId())) {
            throw new IllegalArgumentException("Finished goods have already been received; further inspection is prohibited");
        }
        if (!FinalQualityRules.isFinal(stage.getStageName()) && qualityCheckRepository.countFinalChecklistInspections(stage.getJob().getWorkOrderItem().getWorkOrderItemId()) > 0)
            throw new IllegalArgumentException("Final product inspection has started; document corrections through final quality rework");
        if (qualityCheck.getRemarks() != null && qualityCheck.getRemarks().length() > 255)
            throw new IllegalArgumentException("Inspection remarks must not exceed 255 characters");
        var history = qualityCheckRepository.findByProductionStage_StageId(stageId);
        var latest = history.stream().max(Comparator.comparing(QualityCheck::getQualityCheckId)).orElse(null);
        if (latest != null) {
            if (latest.getCheckDate() != null && qualityCheck.getCheckDate().isBefore(latest.getCheckDate()))
                throw new IllegalArgumentException("Reinspection date cannot be before the previous inspection");
            if (!"FAILED".equals(latest.getResult()))
                throw new IllegalArgumentException("The latest inspection PASSED; no further inspection is allowed");
            QualityRework task = reworks.findByFailedCheck_QualityCheckId(latest.getQualityCheckId())
                .orElseThrow(() -> new IllegalArgumentException("A documented rework task is required before reinspection"));
            if (!"COMPLETED".equals(task.getStatus()))
                throw new IllegalArgumentException("Complete the corrective rework before reinspection");
        }

        if (FinalQualityRules.isFinal(stage.getStageName())) {
            var all = FinalQualityRules.completedManufacturing(stage.getJob().getWorkOrderItem(), jobs, stageRepository);
            FinalQualityRules.requireIntermediateClear(all, qualityCheckRepository, reworks);
            qualityCheck.setRemarks(FinalQualityRules.inspectionRemarks(qualityCheck.getResult(), qualityCheck.getRemarks(), qualityCheck.getChecklist()));
        }

        qualityCheck.setQualityCheckId(null);
        qualityCheck.setProductionStage(stage);
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated()) qualityCheck.setInspectorEmail(auth.getName());

        QualityCheck saved = qualityCheckRepository.saveAndFlush(qualityCheck);
        if ("FAILED".equals(saved.getResult())) {
            QualityRework task = new QualityRework();
            task.setStage(stage);
            task.setFailedCheck(saved);
            task.setStatus("OPEN");
            task.setCorrectiveAction(saved.getRemarks().trim());
            task.setCreatedAt(LocalDateTime.now());
            reworks.save(task);
        }
        return saved;
    }

    @Override
    @Transactional(readOnly = true)
    public List<QualityCheck> getAllQualityChecks() {
        return qualityCheckRepository.findAll();
    }

    @Override
    @Transactional(readOnly = true)
    public QualityCheck getQualityCheckById(Long qualityCheckId) {
        return findQualityCheck(qualityCheckId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<QualityCheck> getChecksByProductionStage(Long stageId) {

        if (!stageRepository.existsById(stageId)) {
            throw new ResourceNotFoundException(
                    "Production stage not found with ID: " + stageId);
        }

        return qualityCheckRepository
                .findByProductionStage_StageId(stageId);
    }

    @Override
    @Transactional
    public QualityCheck updateQualityCheck(Long qualityCheckId, QualityCheck updatedCheck) {
        findQualityCheck(qualityCheckId);
        throw new IllegalArgumentException(
                "Recorded quality inspections are immutable. Use an authorised reinspection after rework.");
    }

    @Override
    @Transactional
    public void deleteQualityCheck(Long qualityCheckId) {

        QualityCheck existing = findQualityCheck(qualityCheckId);
        throw new IllegalArgumentException("Quality inspection history cannot be deleted.");
    }
}
