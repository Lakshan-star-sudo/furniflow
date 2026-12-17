package com.furniflow;
import com.furniflow.entity.*;
import com.furniflow.repository.*;
import com.furniflow.service.*;
import org.junit.jupiter.api.Test;
import java.time.*;
import java.math.BigDecimal;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class Stage10ReportTests {
    final OrderRepository orders=mock(OrderRepository.class);
    final OrderProductRepository lines=mock(OrderProductRepository.class);
    final InvoiceRepository invoices=mock(InvoiceRepository.class);
    final PaymentRepository payments=mock(PaymentRepository.class);
    final LocationInventoryService inventory=mock(LocationInventoryService.class);
    final MaterialRepository materials=mock(MaterialRepository.class);
    final WorkOrderRepository work=mock(WorkOrderRepository.class);
    final QualityCheckRepository quality=mock(QualityCheckRepository.class);
    final FinishedGoodsReceiptRepository receipts=mock(FinishedGoodsReceiptRepository.class);
    final PurchaseOrderRepository purchases=mock(PurchaseOrderRepository.class);
    final PurchaseOrderLineRepository purchaseLines=mock(PurchaseOrderLineRepository.class);
    final DeliveryRepository deliveries=mock(DeliveryRepository.class);
    final BusinessReportService service=new BusinessReportService(orders,lines,invoices,payments,inventory,materials,work,quality,receipts,purchases,purchaseLines,deliveries);
    static LocalDate day(int d){return LocalDate.of(2026,12,d);}
    static BigDecimal n(String s){return new BigDecimal(s);}
    static void value(BusinessReportService.Report r,String label,String expected){var v=r.metrics().stream().filter(m->m.label().equals(label)).findFirst().orElseThrow();assertEquals(0,n(expected).compareTo(n(v.value().toString())));}
    static Order order(long id,String status,int d,String total){var o=new Order();o.setOrderId(id);o.setOrderDate(day(d));o.setStatus(status);o.setTotalAmount(n(total));return o;}
    static Invoice invoice(long id,String amount,int d){var i=new Invoice();i.setInvoiceId(id);i.setTotalAmount(n(amount));i.setInvoiceDate(day(d));return i;}
    static Payment payment(long id,Invoice i,String amount,int d){var p=new Payment();p.setPaymentId(id);p.setInvoice(i);p.setAmount(n(amount));p.setPaymentDate(day(d));return p;}
    @Test void salesUsesInclusiveDateAndExcludesDraftAndCancelledFromCommittedValue(){
        var a=order(1,"CONFIRMED",1,"11400");var b=order(2,"PENDING",2,"5700");var c=order(3,"CANCELLED",2,"8000");var d=order(4,"COMPLETED",3,"2500");
        var l=new OrderProduct();l.setOrder(a);l.setQuantity(4);
        when(orders.findAll()).thenReturn(List.of(a,b,c,d));when(lines.findAll()).thenReturn(List.of(l));
        var r=service.get("sales","2026-12-01","2026-12-02");value(r,"Orders","3");value(r,"Committed order value","11400");assertEquals(1,r.tables().get(0).rows().get(0).get(5));assertEquals(4L,r.tables().get(0).rows().get(0).get(6));
    }
    @Test void financeSeparatesPaymentDateFromInvoiceDateAndUsesAllPaymentsForBalance(){
        var a=invoice(1,"1000",1);var b=invoice(2,"500",2);var c=invoice(3,"600",3);
        when(invoices.findAll()).thenReturn(List.of(a,b,c));when(payments.findAll()).thenReturn(List.of(payment(1,a,"300",1),payment(2,a,"200",3),payment(3,b,"600",2),payment(4,c,"50",2)));
        var r=service.get("finance","2026-12-01","2026-12-02");value(r,"Invoice value","1500");value(r,"Cash received in period","950");value(r,"Current outstanding on selected invoices","500");value(r,"Overpayment on selected invoices","100");assertEquals(3,r.tables().get(1).rows().size());
    }
    @Test void inventoryUsesCurrentSnapshotAndPreservesUnits(){
        var locs=List.of(new LocationInventoryService.Location("UNALLOCATED","Unallocated"),new LocationInventoryService.Location("SHOWROOM:1","Showroom"));
        var bs=List.of(new LocationInventoryService.Balance(1L,"Chair","UNALLOCATED",16,0,16),new LocationInventoryService.Balance(1L,"Chair","SHOWROOM:1",5,4,1));
        when(inventory.snapshot()).thenReturn(new LocationInventoryService.Snapshot(locs,bs,List.of(),List.of()));
        var m=new Material();m.setMaterialId(1L);m.setMaterialName("Wood");m.setUnit("kg");m.setQuantityInStock(n("5"));m.setMinimumStockLevel(n("5"));when(materials.findAll()).thenReturn(List.of(m));
        var r=service.get("inventory",null,null);value(r,"Furniture physical units","21");value(r,"Reserved furniture units","4");value(r,"Available furniture units","17");value(r,"Materials at or below minimum","1");assertEquals("kg",r.tables().get(1).rows().get(0).get(4));
    }
    @Test void productionCountsInspectionAttemptsNotUniqueFurniture(){
        var a=new QualityCheck();a.setQualityCheckId(1L);a.setCheckDate(day(1));a.setResult("FAILED");var b=new QualityCheck();b.setQualityCheckId(2L);b.setCheckDate(day(2));b.setResult("PASSED");
        when(quality.findAll()).thenReturn(List.of(a,b));var r=service.get("production",null,null);value(r,"Passed inspections","1");value(r,"Failed inspections","1");assertEquals(2,r.tables().get(1).rows().size());
    }
    @Test void purchasingUsesAgreedLinePriceAndOutstandingQuantity(){
        var p=new PurchaseOrder();p.id=1L;p.status="PARTIALLY_RECEIVED";p.createdDate=day(1);var l=new PurchaseOrderLine();l.purchaseOrder=p;l.quantity=n("100");l.receivedQuantity=n("60");l.unitPrice=n("25.50");
        when(purchases.findAll()).thenReturn(List.of(p));when(purchaseLines.findAll()).thenReturn(List.of(l));var r=service.get("purchasing",null,null);value(r,"Approved / received order value","2550");assertEquals(n("40"),r.tables().get(1).rows().get(0).get(6));
    }
    @Test void deliveryDoesNotInventActualDeliveryTimestamp(){
        var d=new Delivery();d.setDeliveryId(1L);d.setDeliveryDate(day(2));d.setStatus("DELIVERED");when(deliveries.findAll()).thenReturn(List.of(d));var r=service.get("delivery","2026-12-02","2026-12-02");value(r,"Delivered","1");assertEquals("—",r.tables().get(0).rows().get(0).get(6));
    }
    @Test void rejectsInvalidDatesAndUnknownReport(){assertThrows(IllegalArgumentException.class,()->service.get("sales","2026-12-04","2026-12-01"));assertThrows(IllegalArgumentException.class,()->service.get("sales","invalid",null));assertThrows(IllegalArgumentException.class,()->service.get("other",null,null));verifyNoInteractions(orders);}
    @Test void emptyReportHasZeroAmounts(){var r=service.get("finance",null,null);value(r,"Invoice value","0");value(r,"Cash received in period","0");value(r,"Current outstanding on selected invoices","0");assertTrue(r.tables().stream().allMatch(t->t.rows().isEmpty()));}
}
