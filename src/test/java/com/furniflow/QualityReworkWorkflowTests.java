package com.furniflow;

import com.furniflow.entity.*;
import com.furniflow.repository.*;
import com.furniflow.service.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import java.time.LocalDate;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class QualityReworkWorkflowTests {
    @Mock QualityCheckRepository checks;
    @Mock JobRepository jobs;
    @Mock WorkOrderItemRepository items;
    @Mock ProductionStageRepository stages;
    @Mock QualityReworkRepository reworks;
    @Mock FinishedGoodsReceiptRepository receipts;
    private ProductionStage stage() {
        WorkOrderItem item=new WorkOrderItem(); item.setWorkOrderItemId(12L);
        Job job=new Job(); job.setWorkOrderItem(item);
        ProductionStage stage=new ProductionStage(); stage.setStageId(3L);
        stage.setJob(job); stage.setStatus("COMPLETED"); return stage;
    }
    private QualityCheck check(Long id, String result) {
        QualityCheck qc=new QualityCheck(); qc.setQualityCheckId(id); qc.setResult(result);
        qc.setCheckDate(LocalDate.now()); qc.setRemarks("Fix the joint"); return qc;
    }
    @Test void failedInspectionCreatesReworkTask() {
        stubInspectionStage();
        when(checks.findByProductionStage_StageId(3L)).thenReturn(List.of());
        when(checks.saveAndFlush(any())).thenAnswer(i -> i.getArgument(0));
        var input=check(null,"FAILED");
        new QualityCheckServiceImpl(checks,stages,reworks,receipts,jobs,items).createQualityCheck(3L,input);
        verify(reworks).save(argThat(r -> "OPEN".equals(r.getStatus()) && "Fix the joint".equals(r.getCorrectiveAction())));
    }
    @Test void failedInspectionCannotBeRetriedBeforeCorrection() {
        var qc=check(7L,"FAILED");
        stubInspectionStage();
        when(checks.findByProductionStage_StageId(3L)).thenReturn(List.of(qc));
        when(reworks.findByFailedCheck_QualityCheckId(7L)).thenReturn(Optional.of(task(qc,"OPEN")));
        var service=new QualityCheckServiceImpl(checks,stages,reworks,receipts,jobs,items);
        assertThrows(IllegalArgumentException.class,()->service.createQualityCheck(3L,check(null,"PASSED")));
        verify(checks,never()).saveAndFlush(any());
    }
    @Test void completedCorrectionEnablesReinspection() {
        var qc=check(7L,"FAILED");
        stubInspectionStage();
        when(checks.findByProductionStage_StageId(3L)).thenReturn(List.of(qc));
        when(reworks.findByFailedCheck_QualityCheckId(7L)).thenReturn(Optional.of(task(qc,"COMPLETED")));
        when(checks.saveAndFlush(any())).thenAnswer(i -> i.getArgument(0));
        var service=new QualityCheckServiceImpl(checks,stages,reworks,receipts,jobs,items);
        assertEquals("PASSED",service.createQualityCheck(3L,check(null,"PASSED")).getResult());
    }
    @Test void passedInspectionCannotBeSubmittedAgain() {
        stubInspectionStage();
        when(checks.findByProductionStage_StageId(3L)).thenReturn(List.of(check(8L,"PASSED")));
        assertThrows(IllegalArgumentException.class,()->new QualityCheckServiceImpl(checks,stages,reworks,receipts,jobs,items)
            .createQualityCheck(3L,check(null,"PASSED")));
    }
    @Test void cannotCompleteTaskWithoutCorrectionNotes() {
        assertThrows(IllegalArgumentException.class,()->new QualityReworkService(reworks,stages,checks,receipts).complete(5L,"  "));
    }
    @Test void cannotCompleteTaskTwice() {
        var qc=check(7L,"FAILED"); var task=task(qc,"COMPLETED");
        when(reworks.findById(5L)).thenReturn(Optional.of(task));
        when(stages.findByIdForInspection(3L)).thenReturn(Optional.of(stage()));
        assertThrows(IllegalArgumentException.class,()->new QualityReworkService(reworks,stages,checks,receipts).complete(5L,"Fixed"));
    }
    private void stubInspectionStage() {
        var stage=stage();
        when(stages.findById(3L)).thenReturn(Optional.of(stage));
        when(stages.findByIdForInspection(3L)).thenReturn(Optional.of(stage));
        when(items.findByIdForQualityHandoff(12L)).thenReturn(Optional.of(stage.getJob().getWorkOrderItem()));
    }
    private QualityRework task(QualityCheck qc,String status) {
        QualityRework task=new QualityRework(); task.setStage(stage()); task.setFailedCheck(qc); task.setStatus(status);return task;
    }
}
