package com.furniflow;
import com.furniflow.entity.*;
import com.furniflow.repository.*;
import com.furniflow.service.OrderTimelineService;
import com.furniflow.exception.ResourceNotFoundException;
import java.time.LocalDate;
import java.math.BigDecimal;
import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
class Stage09TimelineTests {
 final OrderRepository orders=mock(OrderRepository.class);
 final OrderProductRepository lines=mock(OrderProductRepository.class);
 final WorkOrderRepository work=mock(WorkOrderRepository.class);
 final WorkOrderItemRepository items=mock(WorkOrderItemRepository.class);
 final JobRepository jobs=mock(JobRepository.class);
 final ProductionStageRepository stages=mock(ProductionStageRepository.class);
 final QualityCheckRepository checks=mock(QualityCheckRepository.class);
 final QualityReworkRepository reworks=mock(QualityReworkRepository.class);
 final FinishedGoodsReceiptRepository receipts=mock(FinishedGoodsReceiptRepository.class);
 final MaterialIssueRepository issues=mock(MaterialIssueRepository.class);
 final InventoryEventRepository inventory=mock(InventoryEventRepository.class);
 final StockReservationRepository reservations=mock(StockReservationRepository.class);
 final InvoiceRepository invoices=mock(InvoiceRepository.class);
 final PaymentRepository payments=mock(PaymentRepository.class);
 final DeliveryRepository deliveries=mock(DeliveryRepository.class);
 final PurchaseOrderRepository purchases=mock(PurchaseOrderRepository.class);
 final PurchaseReceiptRepository purchaseReceipts=mock(PurchaseReceiptRepository.class);
 final OrderTimelineService service=new OrderTimelineService(orders,lines,work,items,jobs,stages,checks,reworks,receipts,issues,inventory,reservations,invoices,payments,deliveries,purchases,purchaseReceipts);
 private Order order(){var o=new Order();o.setOrderId(14L);o.setStatus("COMPLETED");o.setOrderDate(LocalDate.of(2026,12,13));o.setTotalAmount(new BigDecimal("5700"));var c=new Customer();c.setName("Test customer");o.setCustomer(c);var s=new Showroom();s.setShowroomName("Main");o.setShowroom(s);when(orders.findById(14L)).thenReturn(Optional.of(o));return o;}
 @Test void missingOrderReturnsNotFound(){assertThrows(ResourceNotFoundException.class,()->service.get(99L));verifyNoInteractions(work,inventory,payments,deliveries);}
 @Test void historicalDeliveryDoesNotInventCompletionDate(){order();var d=new Delivery();d.setDeliveryId(8L);d.setDeliveryDate(LocalDate.of(2026,12,15));d.setStatus("DELIVERED");when(deliveries.findByOrder_OrderId(14L)).thenReturn(List.of(d));var t=service.get(14L);assertEquals("NOT_INVOICED",t.paymentStatus());assertNull(t.invoiced());assertTrue(t.events().stream().anyMatch(e->e.title().equals("Delivery status: DELIVERED")&&e.when()==null));assertFalse(t.events().stream().anyMatch(e->e.title().equals("Delivery completed")));verify(orders,never()).save(any());}
 @Test void newDeliveryRecordsActualActorAndDoesNotRewriteTime(){var d=new Delivery();d.recordSchedule("sales@example.com");d.recordTransition("IN_TRANSIT","driver@example.com");d.setStatus("IN_TRANSIT");var first=d.getDispatchedAt();assertNotNull(first);d.recordTransition("IN_TRANSIT","someone@example.com");assertEquals(first,d.getDispatchedAt());assertEquals("driver@example.com",d.getDispatchedBy());d.recordTransition("DELIVERED","driver@example.com");assertNotNull(d.getDeliveredAt());assertEquals("driver@example.com",d.getDeliveredBy());}
 @Test void financeUsesActualPaymentsAndOrderScopedHistory(){order();var invoice=new Invoice();invoice.setInvoiceId(8L);invoice.setTotalAmount(new BigDecimal("5700"));invoice.setStatus("PARTIALLY_PAID");when(invoices.findByOrder_OrderId(14L)).thenReturn(Optional.of(invoice));var p=new Payment();p.setPaymentId(1L);p.setAmount(new BigDecimal("3000"));when(payments.findByInvoice_InvoiceId(8L)).thenReturn(List.of(p));var t=service.get(14L);assertEquals(new BigDecimal("3000"),t.received());assertEquals("PARTIALLY_PAID",t.paymentStatus());verify(inventory).findByOrderIdOrderByIdAsc(14L);verify(deliveries).findByOrder_OrderId(14L);}
}
