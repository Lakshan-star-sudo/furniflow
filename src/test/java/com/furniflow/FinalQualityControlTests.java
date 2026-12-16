package com.furniflow;

import com.furniflow.entity.*;
import com.furniflow.repository.*;
import com.furniflow.service.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class FinalQualityControlTests {
    @Mock WorkOrderItemRepository items;
    @Mock JobRepository jobs;
    @Mock ProductionStageRepository stages;
    @Mock QualityCheckRepository checks;
    @Mock QualityReworkRepository reworks;
    @Mock FinishedGoodsReceiptRepository receipts;
    @Mock ProductStockMovementService movements;
    private WorkOrderItem item() {
        var product=new Product(); product.setProductType(ProductType.MANUFACTURED);
        var line=new OrderProduct(); line.setProduct(product);
        var item=new WorkOrderItem(); item.setWorkOrderItemId(12L); item.setOrderProduct(line); item.setQuantity(2); item.setStatus("COMPLETED");return item;
    }
    private Job job(WorkOrderItem item) {var job=new Job();job.setJobId(9L);job.setWorkOrderItem(item);job.setStatus("COMPLETED");return job;}
    private ProductionStage stage(Job job,Long id,String name,String status){var s=new ProductionStage();s.setJob(job);s.setStageId(id);s.setStageName(name);s.setStatus(status);return s;}
    private Map<String,String> pass(){var map=new HashMap<String,String>();FinalQualityRules.CHECKLIST.forEach(k->map.put(k,"PASS"));return map;}
    private QualityCheck inspection(String result){var q=new QualityCheck();q.setResult(result);q.setRemarks("All surfaces checked");q.setChecklist(pass());return q;}
    private void setupFinal(ProductionStage marker, ProductionStage operation){
        var item=marker.getJob().getWorkOrderItem();
        when(stages.findById(marker.getStageId())).thenReturn(Optional.of(marker));
        when(items.findByIdForQualityHandoff(12L)).thenReturn(Optional.of(item));
        when(stages.findByIdForInspection(marker.getStageId())).thenReturn(Optional.of(marker));
        when(jobs.findByWorkOrderItem_WorkOrderItemId(12L)).thenReturn(List.of(marker.getJob()));
        when(stages.findByJob_JobId(9L)).thenReturn(List.of(operation,marker));
    }
    @Test void finalApprovalRejectsIncompleteManufacturing(){
        var job=job(item());var marker=stage(job,2L,"Final Inspection","COMPLETED");
        setupFinal(marker,stage(job,1L,"Assembly","IN_PROGRESS"));
        assertThrows(IllegalArgumentException.class,()->new QualityCheckServiceImpl(checks,stages,reworks,receipts,jobs,items).createQualityCheck(2L,inspection("PASSED")));
        verify(checks,never()).saveAndFlush(any());
    }
    @Test void finalApprovalDoesNotRequireIntermediateInspection(){
        var job=job(item());var marker=stage(job,2L,"Final Inspection","COMPLETED");
        setupFinal(marker,stage(job,1L,"Assembly","COMPLETED"));
        when(checks.saveAndFlush(any())).thenAnswer(i->i.getArgument(0));
        var q=new QualityCheckServiceImpl(checks,stages,reworks,receipts,jobs,items).createQualityCheck(2L,inspection("PASSED"));
        assertTrue(q.getRemarks().startsWith("[Final QC:"));
        assertEquals("PASSED",q.getResult());
    }
    @Test void unresolvedIntermediateFailureBlocksFinalApproval(){
        var job=job(item());var marker=stage(job,2L,"Final Inspection","COMPLETED");
        setupFinal(marker,stage(job,1L,"Assembly","COMPLETED"));
        var fail=new QualityCheck();fail.setQualityCheckId(4L);fail.setResult("FAILED");
        // The service reads the final marker history first, then checks intermediate stages.
        when(checks.findByProductionStage_StageId(2L)).thenReturn(List.of());
        when(checks.findByProductionStage_StageId(1L)).thenReturn(List.of(fail));
        var exception = assertThrows(IllegalArgumentException.class,()->new QualityCheckServiceImpl(checks,stages,reworks,receipts,jobs,items).createQualityCheck(2L,inspection("PASSED")));
        assertEquals("Resolve and re-inspect failed intermediate checks before final inspection", exception.getMessage());
        verify(checks,never()).saveAndFlush(any());
    }
    @Test void checklistMustBeCompleteAndConsistent(){
        assertThrows(IllegalArgumentException.class,()->FinalQualityRules.inspectionRemarks("PASSED","",Map.of("dimensions","PASS")));
        var map=pass();map.put("finish","FAIL");
        assertThrows(IllegalArgumentException.class,()->FinalQualityRules.inspectionRemarks("PASSED","Scratch",map));
        assertTrue(FinalQualityRules.inspectionRemarks("FAILED","Scratch",map).contains("finish=FAIL"));
    }
    @Test void notApplicableRequiresExplanation(){
        var map=pass();map.put("joints","NA");
        assertThrows(IllegalArgumentException.class,()->FinalQualityRules.inspectionRemarks("PASSED","",map));
        assertTrue(FinalQualityRules.inspectionRemarks("PASSED","Single-piece design",map).contains("joints=NA"));
    }
    @Test void handoffCreatesFinalMarkerWithoutChangingExistingHistory(){
        var item=item();var job=job(item);var operation=stage(job,1L,"Assembly","COMPLETED");
        when(items.findByIdForQualityHandoff(12L)).thenReturn(Optional.of(item));
        when(jobs.findByWorkOrderItem_WorkOrderItemId(12L)).thenReturn(List.of(job));
        when(stages.findByJob_JobId(9L)).thenReturn(List.of(operation));
        when(stages.saveAndFlush(any())).thenAnswer(i->{ProductionStage s=i.getArgument(0);s.setStageId(2L);return s;});
        assertEquals(List.of(2L),new FinalInspectionHandoffService(items,jobs,stages,checks,reworks,receipts).prepare(12L));
        verify(stages).saveAndFlush(argThat(s->FinalQualityRules.isFinal(s.getStageName())&&"COMPLETED".equals(s.getStatus())));
        verify(checks,never()).save(any());
    }
    @Test void finishedGoodsCannotBeReceivedBeforeFinalApproval(){
        var item=item();var job=job(item);var operation=stage(job,1L,"Assembly","COMPLETED");var marker=stage(job,2L,"Final Inspection","COMPLETED");
        when(items.findByIdForQualityHandoff(12L)).thenReturn(Optional.of(item));
        when(jobs.findByWorkOrderItem_WorkOrderItemId(12L)).thenReturn(List.of(job));
        when(stages.findByJob_JobId(9L)).thenReturn(List.of(operation,marker));
        when(stages.findByIdForInspection(1L)).thenReturn(Optional.of(operation));
        when(stages.findByIdForInspection(2L)).thenReturn(Optional.of(marker));
        assertThrows(IllegalArgumentException.class,()->new FinishedGoodsReleaseService(items,jobs,stages,checks,receipts,movements,reworks).release(12L));
        verifyNoInteractions(movements);
    }
    @Test void duplicateReceiptRejectedBeforeAnyStockMovement(){
        when(items.findByIdForQualityHandoff(12L)).thenReturn(Optional.of(item()));
        when(receipts.existsByWorkOrderItem_WorkOrderItemId(12L)).thenReturn(true);
        assertThrows(IllegalArgumentException.class,()->new FinishedGoodsReleaseService(items,jobs,stages,checks,receipts,movements,reworks).release(12L));
        verifyNoInteractions(movements);
    }
}
