package com.furniflow;
import com.furniflow.entity.*;
import com.furniflow.repository.*;
import com.furniflow.service.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import java.math.BigDecimal;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

@ExtendWith(MockitoExtension.class)
class PurchasingServiceTests {
 @Mock PurchaseOrderRepository orders;
 @Mock PurchaseOrderLineRepository lines;
 @Mock PurchaseReceiptRepository receipts;
 @Mock PurchaseReceiptLineRepository receiptLines;
 @Mock SupplierRepository suppliers;
 @Mock MaterialRepository materials;
 @Mock WorkOrderRepository workOrders;
 @Mock StockMovementRepository movements;
 @Mock MaterialIssueService issues;
 private PurchasingService service(){return new PurchasingService(orders,lines,receipts,receiptLines,suppliers,materials,workOrders,movements,issues);}
 private static BigDecimal bd(String n){return new BigDecimal(n);}
 private PurchaseOrder po(String status){var p=new PurchaseOrder();p.id=1L;p.status=status;p.supplier=new Supplier();p.supplier.setSupplierId(1L);p.supplier.setSupplierName("Test supplier");return p;}
 private PurchaseOrderLine line(PurchaseOrder p){var l=new PurchaseOrderLine();l.id=2L;l.purchaseOrder=p;l.materialId=3L;l.materialName="Timber";l.unit="kg";l.quantity=bd("10.000");l.unitPrice=bd("500.00");return l;}
 private Material material(){var m=new Material();m.setMaterialId(3L);m.setMaterialName("Timber");m.setUnit("kg");m.setStatus("ACTIVE");m.setQuantityInStock(bd("5.000"));m.setUnitCost(bd("500.00"));return m;}
 private PurchasingService.Receive receipt(String ref,String qty){return new PurchasingService.Receive(ref,"Test receipt",List.of(new PurchasingService.ReceiveLine(2L,bd(qty))));}
 @Test void approvalDoesNotChangeStock(){var p=po("DRAFT");when(orders.lock(1L)).thenReturn(Optional.of(p));when(lines.findByPurchaseOrder_IdOrderByIdAsc(1L)).thenReturn(List.of(line(p)));assertEquals("APPROVED",service().approve(1L,"admin").status());verifyNoInteractions(materials,movements);}
 @Test void draftCannotReceive(){var p=po("DRAFT");when(orders.lock(1L)).thenReturn(Optional.of(p));assertThrows(IllegalArgumentException.class,()->service().receive(1L,receipt("DN1","4"),"manager"));verifyNoInteractions(materials,movements);}
 @Test void duplicateReceiptRejected(){var p=po("PARTIALLY_RECEIVED");when(orders.lock(1L)).thenReturn(Optional.of(p));when(receipts.existsByPurchaseOrder_IdAndReference(1L,"DN1")).thenReturn(true);var ex=assertThrows(IllegalArgumentException.class,()->service().receive(1L,receipt(" dn1 ","4"),"manager"));assertTrue(ex.getMessage().contains("already recorded"));verifyNoInteractions(materials,movements);}
 @Test void overReceiptRejectedBeforeStockLock(){var p=po("PARTIALLY_RECEIVED");var l=line(p);l.receivedQuantity=bd("6.000");when(orders.lock(1L)).thenReturn(Optional.of(p));when(lines.findByPurchaseOrder_IdOrderByIdAsc(1L)).thenReturn(List.of(l));assertThrows(IllegalArgumentException.class,()->service().receive(1L,receipt("DN2","5"),"manager"));verifyNoInteractions(materials,movements);}
 @Test void receiptForAnotherOrderRejected(){var p=po("APPROVED");when(orders.lock(1L)).thenReturn(Optional.of(p));when(lines.findByPurchaseOrder_IdOrderByIdAsc(1L)).thenReturn(List.of(line(p)));assertThrows(IllegalArgumentException.class,()->service().receive(1L,new PurchasingService.Receive("DN1","",List.of(new PurchasingService.ReceiveLine(999L,bd("1")))),"manager"));verifyNoInteractions(materials,movements);}
 @Test void partialAndFinalReceiptAddStockAndLedgerExactlyOnceEach(){var p=po("APPROVED");var l=line(p);var m=material();when(orders.lock(1L)).thenReturn(Optional.of(p));when(lines.findByPurchaseOrder_IdOrderByIdAsc(1L)).thenReturn(List.of(l));when(materials.findByIdForUpdate(3L)).thenReturn(Optional.of(m));when(receipts.saveAndFlush(any())).thenAnswer(i->{PurchaseReceipt r=i.getArgument(0);r.id=8L;return r;});var s=service();assertEquals("PARTIALLY_RECEIVED",s.receive(1L,receipt("DN1","4.125"),"manager").status());assertEquals(bd("9.125"),m.getQuantityInStock());assertEquals(bd("4.125"),l.receivedQuantity);assertEquals("RECEIVED",s.receive(1L,receipt("DN2","5.875"),"manager").status());assertEquals(bd("15.000"),m.getQuantityInStock());assertEquals(bd("10.000"),l.receivedQuantity);verify(movements).saveAndFlush(argThat(x->"STOCK_IN".equals(x.getMovementType())&&bd("4.125").equals(x.getQuantity())));verify(movements).saveAndFlush(argThat(x->"STOCK_IN".equals(x.getMovementType())&&bd("5.875").equals(x.getQuantity())));verify(receiptLines,times(2)).save(any());}
 @Test void invalidPrecisionRejected(){var p=po("APPROVED");when(orders.lock(1L)).thenReturn(Optional.of(p));when(lines.findByPurchaseOrder_IdOrderByIdAsc(1L)).thenReturn(List.of(line(p)));assertThrows(IllegalArgumentException.class,()->service().receive(1L,receipt("DN1","0.0001"),"manager"));verifyNoInteractions(materials,movements);}
 @Test void cancellationWithReceiptsRejected(){var p=po("PARTIALLY_RECEIVED");when(orders.lock(1L)).thenReturn(Optional.of(p));assertThrows(IllegalArgumentException.class,()->service().cancel(1L,"admin"));verifyNoInteractions(materials,movements);}
 @Test void workShortageDeductsOnlyOutstandingLinkedPurchases(){var p=po("APPROVED");var l=line(p);l.quantity=bd("3");when(lines.openLinesForWork(9L)).thenReturn(List.of(l));when(issues.preview(9L)).thenReturn(new MaterialIssueService.Preview(9L,10L,"PENDING",false,null,false,List.of(),List.of(new MaterialIssueService.Line(3L,"Timber","kg",bd("10"),bd("5"),bd("5")))));when(materials.findById(3L)).thenReturn(Optional.of(material()));var row=service().suggestions(9L).get(0);assertEquals(0,bd("2").compareTo(row.suggestedQuantity()));verify(lines,never()).openLines();}
 @Test void createDraftUsesServerMaterialAndValidatesDuplicateLines(){var m=material();var supplier=po("DRAFT").supplier;when(suppliers.findById(1L)).thenReturn(Optional.of(supplier));when(materials.findById(3L)).thenReturn(Optional.of(m));var l=new PurchasingService.LineInput(3L,bd("4"),bd("20"));assertThrows(IllegalArgumentException.class,()->service().create(new PurchasingService.Create(1L,null,null,"",List.of(l,l)),"manager"));verify(orders,never()).saveAndFlush(any());verifyNoInteractions(movements);}
}
