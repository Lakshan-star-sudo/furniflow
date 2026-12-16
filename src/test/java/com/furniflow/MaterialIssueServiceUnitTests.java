package com.furniflow;

import com.furniflow.entity.*;
import com.furniflow.repository.*;
import com.furniflow.service.MaterialIssueService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import java.math.BigDecimal;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MaterialIssueServiceUnitTests {
    @Mock WorkOrderRepository works;
    @Mock WorkOrderItemRepository items;
    @Mock BomItemRepository bom;
    @Mock MaterialRepository materials;
    @Mock MaterialIssueRepository issues;
    @Mock StockMovementRepository ledger;
    MaterialIssueService service;
    WorkOrder work;
    Product product;
    Material wood;

    @BeforeEach void init(){
        service=new MaterialIssueService(works,items,bom,materials,issues,ledger);
        work=new WorkOrder();work.setWorkOrderId(7L);work.setStatus("PENDING");
        Order order=new Order();order.setOrderId(8L);work.setOrder(order);
        product=new Product();product.setProductId(11L);product.setProductName("Dining Chair");
        product.setProductType(ProductType.MANUFACTURED);
        wood=new Material();wood.setMaterialId(3L);wood.setMaterialName("Wood");wood.setUnit("kg");
        wood.setQuantityInStock(new BigDecimal("80"));
    }
    private void setupRecipe(int qty, String perUnit){
        WorkOrderItem item=new WorkOrderItem();item.setWorkOrder(work);item.setQuantity(qty);
        OrderProduct op=new OrderProduct();op.setProduct(product);item.setOrderProduct(op);
        BomItem recipe=new BomItem();recipe.setMaterial(wood);
        recipe.setQuantityPerUnit(new BigDecimal(perUnit));
        when(items.findByWorkOrder_WorkOrderId(7L)).thenReturn(List.of(item));
        when(bom.findByProductProductIdOrderByBomItemIdAsc(11L)).thenReturn(List.of(recipe));
    }
    @Test void previewCalculatesBomWithoutStockUpdates(){
        when(works.findById(7L)).thenReturn(Optional.of(work));
        setupRecipe(2,"2.150");
        var p=service.preview(7L);
        assertTrue(p.ready());assertFalse(p.issued());
        assertEquals(0,p.materials().get(0).required().compareTo(new BigDecimal("4.300")));
        verify(materials,never()).save(any());verify(ledger,never()).save(any());
    }
    @Test void issueDeductsAndRecordsAnAuditableLedgerMovement(){
        when(works.findByIdForUpdate(7L)).thenReturn(Optional.of(work));
        setupRecipe(2,"2.150");
        when(materials.findByIdForUpdate(3L)).thenReturn(Optional.of(wood));
        when(issues.saveAndFlush(any())).thenAnswer(inv->{MaterialIssue issue=inv.getArgument(0);return issue;});
        var result=service.issue(7L);
        assertEquals(0,wood.getQuantityInStock().compareTo(new BigDecimal("75.700")));
        assertEquals(1,result.materials().size());
        verify(materials).save(wood);
        verify(ledger).save(argThat(m->"STOCK_OUT".equals(m.getMovementType())
            &&m.getMaterialIssue()!=null
            &&m.getQuantity().compareTo(new BigDecimal("4.300"))==0));
    }
    @Test void duplicateIssueRejectsBeforeReadingBomOrDeducting(){
        when(works.findByIdForUpdate(7L)).thenReturn(Optional.of(work));
        when(issues.existsByWorkOrderWorkOrderId(7L)).thenReturn(true);
        assertThrows(IllegalArgumentException.class,()->service.issue(7L));
        verify(materials,never()).save(any());verify(ledger,never()).save(any());
    }
    @Test void missingBomBlocksIssue(){
        when(works.findByIdForUpdate(7L)).thenReturn(Optional.of(work));
        WorkOrderItem item=new WorkOrderItem();item.setQuantity(1);
        OrderProduct line=new OrderProduct();line.setProduct(product);item.setOrderProduct(line);
        when(items.findByWorkOrder_WorkOrderId(7L)).thenReturn(List.of(item));
        assertThrows(IllegalArgumentException.class,()->service.issue(7L));
        verify(issues,never()).saveAndFlush(any());verify(materials,never()).save(any());
    }
    @Test void insufficientStockRejectsWithoutAnyWrites(){
        wood.setQuantityInStock(new BigDecimal("2"));
        when(works.findByIdForUpdate(7L)).thenReturn(Optional.of(work));
        setupRecipe(2,"2.150");
        when(materials.findByIdForUpdate(3L)).thenReturn(Optional.of(wood));
        assertThrows(IllegalArgumentException.class,()->service.issue(7L));
        verify(issues,never()).saveAndFlush(any());verify(materials,never()).save(any());
        verify(ledger,never()).save(any());
    }
    @Test void completedWorkOrderCannotConsumeMaterials(){
        work.setStatus("COMPLETED");
        when(works.findByIdForUpdate(7L)).thenReturn(Optional.of(work));
        assertThrows(IllegalArgumentException.class,()->service.issue(7L));
        verify(materials,never()).save(any());
    }
    @Test void emptyWorkOrderCannotIssue(){
        when(works.findByIdForUpdate(7L)).thenReturn(Optional.of(work));
        assertThrows(IllegalArgumentException.class,()->service.issue(7L));
        verify(issues,never()).saveAndFlush(any());
    }
    @Test void existingIssuePreviewShowsIssuedWithoutReplanning(){
        when(works.findById(7L)).thenReturn(Optional.of(work));
        MaterialIssue existing=new MaterialIssue();existing.setWorkOrder(work);
        when(issues.findByWorkOrderWorkOrderId(7L)).thenReturn(Optional.of(existing));
        var result=service.preview(7L);
        assertTrue(result.issued());assertFalse(result.ready());
        verifyNoInteractions(items,bom);
    }
}
