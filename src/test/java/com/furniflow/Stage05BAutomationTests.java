package com.furniflow;
import com.furniflow.entity.*;
import com.furniflow.repository.*;
import com.furniflow.service.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import java.util.*;
import java.time.LocalDate;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
@ExtendWith(MockitoExtension.class)
class Stage05BAutomationTests {
    @Mock OrderRepository orders; @Mock WorkOrderRepository works; @Mock WorkOrderItemRepository items;
    @Mock OrderProductRepository lines; @Mock FinishedGoodsReceiptRepository receipts; @Mock DeliveryRepository deliveries;
    @Mock ProductionRoutingService routes; @Mock JobRepository jobs; @Mock ProductionStageRepository stages;
    @Mock MaterialIssueRepository issues; @Mock QualityCheckRepository checks; @Mock QualityReworkRepository reworks;
    @Mock FinalInspectionHandoffService handoff; @Mock FinishedGoodsReleaseService release;
    @Mock OrderLifecycleService lifecycleMock; @Mock LocationInventoryService inventory;
    private ProductionControlService control(){return new ProductionControlService(works,items,jobs,stages,issues,checks,reworks,receipts,handoff,lifecycleMock,release,inventory);}
    private OrderLifecycleService lifecycle(){return new OrderLifecycleService(orders,works,items,lines,receipts,deliveries);}
    private Order order(){var o=new Order();o.setOrderId(9L);o.setStatus("CONFIRMED");o.setRequiredDate(LocalDate.now().plusDays(3));return o;}
    private OrderProduct line(Order o,ProductType type){var p=new Product();p.setProductId(2L);p.setProductType(type);p.setProductName("Test table");var l=new OrderProduct();l.setOrderProductId(10L);l.setOrder(o);l.setProduct(p);l.setQuantity(2);return l;}
    private WorkOrder work(Order o){var w=new WorkOrder();w.setWorkOrderId(8L);w.setOrder(o);w.setStatus("PENDING");return w;}
    private WorkOrderItem item(WorkOrder w,OrderProduct l){var i=new WorkOrderItem();i.setWorkOrderItemId(8L);i.setWorkOrder(w);i.setOrderProduct(l);i.setQuantity(2);return i;}
    private FinishedGoodsReceipt receipt(WorkOrderItem item){var m=new ProductStockMovement();m.setProduct(item.getOrderProduct().getProduct());m.setQuantity(item.getQuantity());m.setMovementType("STOCK_IN");var r=new FinishedGoodsReceipt();r.setWorkOrderItem(item);r.setMovement(m);return r;}
    private Delivery delivery(Order o){var d=new Delivery();d.setDeliveryId(8L);d.setOrder(o);return d;}
    private ProductionStage stage(long id,String state){var s=new ProductionStage();s.setStageId(id);s.setStatus(state);return s;}
    @Test void routingRejectsDuplicatesAndManualFinalQa(){assertThrows(IllegalArgumentException.class,()->ProductionRoutingService.validate(List.of("Cut","cut")));assertThrows(IllegalArgumentException.class,()->ProductionRoutingService.validate(List.of("Final Inspection")));assertEquals(List.of("Cut","Assemble"),ProductionRoutingService.validate(List.of(" Cut ","Assemble")));}
    @Test void operationSequenceCannotSkipOrCompleteBeforeStart(){var a=stage(1L,"PENDING");var b=stage(2L,"PENDING");assertThrows(IllegalArgumentException.class,()->ProductionControlService.requireSequence(List.of(a,b),b,"START"));assertThrows(IllegalArgumentException.class,()->ProductionControlService.requireSequence(List.of(a,b),a,"COMPLETE"));ProductionControlService.requireSequence(List.of(a,b),a,"START");a.setStatus("IN_PROGRESS");ProductionControlService.requireSequence(List.of(a,b),a,"COMPLETE");a.setStatus("COMPLETED");ProductionControlService.requireSequence(List.of(a,b),b,"START");}
    @Test void planningCopiesOrderedTemplateAndExcludesResale(){var o=order();var l=line(o,ProductType.MANUFACTURED);var resale=line(o,ProductType.RESALE);when(orders.findByIdForUpdate(9L)).thenReturn(Optional.of(o));when(lines.findByOrderOrderId(9L)).thenReturn(List.of(l,resale));when(routes.required(2L)).thenReturn(List.of("Cut","Assembly"));when(works.saveAndFlush(any())).thenAnswer(a->{WorkOrder w=a.getArgument(0);w.setWorkOrderId(8L);return w;});var result=new ManufacturingPlanService(orders,lines,works,items,routes,jobs,stages).plan(9L);assertEquals(1,result.plannedFurnitureLines());assertEquals("IN_PRODUCTION",o.getStatus());verify(items).saveAndFlush(argThat(i->i.getQuantity()==2&&i.getWorkOrder().isManagedRouting()));verify(jobs).saveAndFlush(any());var ordered=inOrder(stages);ordered.verify(stages).saveAndFlush(argThat(s->"Cut".equals(s.getStageName())&&"PENDING".equals(s.getStatus())));ordered.verify(stages).saveAndFlush(argThat(s->"Assembly".equals(s.getStageName())));}
    @Test void missingRoutingDoesNotWritePartialPlan(){var o=order();when(orders.findByIdForUpdate(9L)).thenReturn(Optional.of(o));when(lines.findByOrderOrderId(9L)).thenReturn(List.of(line(o,ProductType.MANUFACTURED)));when(routes.required(2L)).thenThrow(new IllegalArgumentException("Missing routing"));assertThrows(IllegalArgumentException.class,()->new ManufacturingPlanService(orders,lines,works,items,routes,jobs,stages).plan(9L));verify(works,never()).saveAndFlush(any());verifyNoInteractions(items,jobs,stages);}
    @Test void manufacturedLineWithoutReceiptCannotDispatch(){var o=order();var l=line(o,ProductType.MANUFACTURED);when(items.findByOrderProduct_OrderProductId(10L)).thenReturn(List.of(item(work(o),l)));assertThrows(IllegalArgumentException.class,()->lifecycle().requireDispatch(o,delivery(o),List.of(l)));}
    @Test void correctReceiptSynchronizesWorkAndSalesOrder(){var o=order();o.setStatus("IN_PRODUCTION");var l=line(o,ProductType.MANUFACTURED);var w=work(o);var i=item(w,l);when(works.findByOrder_OrderId(9L)).thenReturn(List.of(w));when(items.findByWorkOrder_WorkOrderId(8L)).thenReturn(List.of(i));when(lines.findByOrderOrderId(9L)).thenReturn(List.of(l));when(items.findByOrderProduct_OrderProductId(10L)).thenReturn(List.of(i));when(receipts.findByWorkOrderItem_WorkOrderItemId(8L)).thenReturn(Optional.of(receipt(i)));lifecycle().afterReceipt(o);assertEquals("COMPLETED",w.getStatus());assertEquals("READY_FOR_FULFILLMENT",o.getStatus());}
    @Test void dispatchAndDeliverySynchronizeWithoutPaymentDependency(){var o=order();var d=delivery(o);d.setStockIssued(true);d.setStatus("IN_TRANSIT");lifecycle().afterDelivery(o,d);assertEquals("IN_TRANSIT",o.getStatus());d.setStatus("DELIVERED");lifecycle().afterDelivery(o,d);assertEquals("COMPLETED",o.getStatus());}
    @Test void duplicateLegacyDispatchIsBlocked(){var o=order();var d=delivery(o);var earlier=delivery(o);earlier.setDeliveryId(7L);earlier.setStatus("DELIVERED");earlier.setStockIssued(true);when(deliveries.findByOrder_OrderId(9L)).thenReturn(List.of(earlier,d));assertThrows(IllegalArgumentException.class,()->lifecycle().requireDispatch(o,d,List.of(line(o,ProductType.RESALE))));}
    @Test void reconciliationUsesExistingDeliveryEvidenceOnly(){var o=order();o.setStatus("IN_PRODUCTION");var d=delivery(o);d.setStatus("DELIVERED");d.setStockIssued(true);when(orders.findByIdForUpdate(9L)).thenReturn(Optional.of(o));when(deliveries.findByOrder_OrderId(9L)).thenReturn(List.of(d));var l=lifecycle();assertEquals("COMPLETED",l.reconcile(9L).proposedStatus());assertEquals("COMPLETED",o.getStatus());assertEquals("COMPLETED",l.reconcile(9L).proposedStatus());verify(deliveries,never()).save(any());verifyNoInteractions(receipts);}
    @Test void reconciliationDoesNotInventStockIssueForLegacyDelivery(){var o=order();var d=delivery(o);d.setStatus("DELIVERED");when(orders.findByIdForUpdate(9L)).thenReturn(Optional.of(o));when(deliveries.findByOrder_OrderId(9L)).thenReturn(List.of(d));assertEquals("CONFIRMED",lifecycle().reconcile(9L).proposedStatus());verify(orders,never()).save(any());}

    private ProductionStage managedOperation(String status){
        var o=order();o.setStatus("IN_PRODUCTION");var w=work(o);w.setManagedRouting(true);var i=item(w,line(o,ProductType.MANUFACTURED));var j=new Job();j.setJobId(12L);j.setWorkOrderItem(i);j.setStatus(status);j.setStartDate(LocalDate.now());var step=stage(21L,status);step.setJob(j);step.setStageName("Cut");step.setStartDate(LocalDate.now());
        when(stages.findOrderIdForStage(21L)).thenReturn(Optional.of(9L));when(lifecycleMock.lock(9L)).thenReturn(o);when(stages.findById(21L)).thenReturn(Optional.of(step));when(works.findByIdForUpdate(8L)).thenReturn(Optional.of(w));when(items.findByIdForQualityHandoff(8L)).thenReturn(Optional.of(i));return step;
    }
    @Test void materialIssueRequiredBeforeOperation(){managedOperation("PENDING");assertThrows(IllegalArgumentException.class,()->control().progress(21L,"START",null));verify(stages,never()).saveAndFlush(any());verifyNoInteractions(handoff);}
    @Test void completingLastOperationSynchronizesAndCallsQaHandoff(){var step=managedOperation("IN_PROGRESS");var j=step.getJob();var i=j.getWorkOrderItem();when(issues.existsByWorkOrderWorkOrderId(8L)).thenReturn(true);when(jobs.findByWorkOrderItem_WorkOrderItemId(8L)).thenReturn(List.of(j));when(stages.findByJob_JobId(12L)).thenReturn(List.of(step));when(stages.findByIdForInspection(21L)).thenReturn(Optional.of(step));var result=control().progress(21L,"COMPLETE","Finished cutting");assertTrue(result.readyForQa());assertEquals("COMPLETED",j.getStatus());assertEquals("COMPLETED",i.getStatus());assertEquals("IN_PROGRESS",i.getWorkOrder().getStatus());verify(handoff).prepare(8L);}
}
