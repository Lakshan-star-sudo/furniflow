package com.furniflow;

import com.furniflow.entity.*;
import com.furniflow.repository.*;
import com.furniflow.service.WorkOrderServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import java.time.LocalDate;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

@ExtendWith(MockitoExtension.class)
class WorkOrderAutoAllocationTests {
    @Mock WorkOrderRepository workOrders;
    @Mock OrderRepository orders;
    @Mock OrderProductRepository orderProducts;
    @Mock WorkOrderItemRepository workOrderItems;
    WorkOrderServiceImpl service;
    Order order;
    OrderProduct manufactured;

    @BeforeEach void setup() {
        service = new WorkOrderServiceImpl(workOrders, orders, orderProducts, workOrderItems);
        order = new Order(); order.setOrderId(8L);
        Product product = new Product(); product.setProductId(12L);
        product.setProductType(ProductType.MANUFACTURED);
        manufactured = new OrderProduct(); manufactured.setOrderProductId(11L);
        manufactured.setOrder(order); manufactured.setProduct(product); manufactured.setQuantity(2);
    }
    private WorkOrder pending() {
        WorkOrder wo = new WorkOrder(); wo.setWorkOrderId(7L);
        wo.setOrder(order); wo.setStatus("PENDING");
        wo.setCreatedDate(LocalDate.now());
        wo.setPlannedCompletionDate(LocalDate.now().plusDays(3));
        return wo;
    }
    @Test void newWorkOrderCopiesManufacturedLines() {
        when(orders.findByIdForUpdate(8L)).thenReturn(Optional.of(order));
        when(workOrders.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(orderProducts.findByOrderOrderId(8L)).thenReturn(List.of(manufactured));
        when(orderProducts.findByIdForUpdate(11L)).thenReturn(Optional.of(manufactured));
        when(workOrderItems.findByOrderProduct_OrderProductId(11L)).thenReturn(List.of());
        service.createWorkOrder(pending(),8L);
        verify(workOrderItems).save(argThat(item -> item.getQuantity()==2 && item.getOrderProduct()==manufactured));
    }
    @Test void existingEmptyWorkOrderCanBePopulated() {
        when(workOrders.findByIdForUpdate(7L)).thenReturn(Optional.of(pending()));
        when(orderProducts.findByOrderOrderId(8L)).thenReturn(List.of(manufactured));
        when(orderProducts.findByIdForUpdate(11L)).thenReturn(Optional.of(manufactured));
        when(workOrderItems.findByOrderProduct_OrderProductId(11L)).thenReturn(List.of());
        assertEquals(1,service.populateMissingItems(7L));
        verify(workOrderItems).save(any(WorkOrderItem.class));
    }
    @Test void existingAllocatedQuantityIsNotDuplicated() {
        WorkOrderItem already = new WorkOrderItem(); already.setQuantity(2);
        when(workOrders.findByIdForUpdate(7L)).thenReturn(Optional.of(pending()));
        when(orderProducts.findByOrderOrderId(8L)).thenReturn(List.of(manufactured));
        when(orderProducts.findByIdForUpdate(11L)).thenReturn(Optional.of(manufactured));
        when(workOrderItems.findByOrderProduct_OrderProductId(11L)).thenReturn(List.of(already));
        assertEquals(0,service.populateMissingItems(7L));
        verify(workOrderItems,never()).save(any());
    }
    @Test void resaleLinesAreNotAllocated() {
        manufactured.getProduct().setProductType(ProductType.RESALE);
        when(workOrders.findByIdForUpdate(7L)).thenReturn(Optional.of(pending()));
        when(orderProducts.findByOrderOrderId(8L)).thenReturn(List.of(manufactured));
        when(orderProducts.findByIdForUpdate(11L)).thenReturn(Optional.of(manufactured));
        assertEquals(0,service.populateMissingItems(7L));
        verify(workOrderItems,never()).save(any());
    }
    @Test void completedWorkOrdersCannotBeBackfilled() {
        WorkOrder wo=pending();wo.setStatus("COMPLETED");
        when(workOrders.findByIdForUpdate(7L)).thenReturn(Optional.of(wo));
        assertThrows(IllegalArgumentException.class,()->service.populateMissingItems(7L));
        verifyNoInteractions(workOrderItems);
    }
}
