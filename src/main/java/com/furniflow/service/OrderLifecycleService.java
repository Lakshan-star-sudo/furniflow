package com.furniflow.service;
import com.furniflow.entity.*;
import com.furniflow.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;
@Service
public class OrderLifecycleService {
    private final OrderRepository orders; private final WorkOrderRepository workOrders;
    private final WorkOrderItemRepository items; private final OrderProductRepository lines;
    private final FinishedGoodsReceiptRepository receipts; private final DeliveryRepository deliveries;
    public OrderLifecycleService(OrderRepository orders,WorkOrderRepository workOrders,WorkOrderItemRepository items,OrderProductRepository lines,FinishedGoodsReceiptRepository receipts,DeliveryRepository deliveries){this.orders=orders;this.workOrders=workOrders;this.items=items;this.lines=lines;this.receipts=receipts;this.deliveries=deliveries;}
    public Order lock(Long id){return orders.findByIdForUpdate(id).orElseThrow(()->new IllegalArgumentException("Sales order not found"));}
    public static boolean confirmed(Order order){return Set.of("CONFIRMED","IN_PRODUCTION","READY_FOR_FULFILLMENT","IN_TRANSIT").contains(Objects.toString(order.getStatus(),""));}
    private boolean received(WorkOrderItem item){return receipts.findByWorkOrderItem_WorkOrderItemId(item.getWorkOrderItemId()).filter(r->r.getMovement()!=null && "STOCK_IN".equals(r.getMovement().getMovementType()) && Objects.equals(r.getMovement().getQuantity(),item.getQuantity()) && Objects.equals(r.getMovement().getProduct().getProductId(),item.getOrderProduct().getProduct().getProductId())).isPresent();}
    public boolean manufacturingReady(Order order,List<OrderProduct> orderLines){
        if(orderLines.isEmpty()) return false;
        for(var line:orderLines){
            if(line.getQuantity()==null||line.getQuantity()<=0||line.getProduct()==null)return false;
            if(line.getProduct().getProductType()!=ProductType.MANUFACTURED)continue;
            var allocations=items.findByOrderProduct_OrderProductId(line.getOrderProductId());
            long total=0;
            for(var item:allocations){
                if(item.getQuantity()==null||item.getQuantity()<=0||!Objects.equals(item.getWorkOrder().getOrder().getOrderId(),order.getOrderId())||!received(item)) return false;
                total+=item.getQuantity();
            }
            if(total!=line.getQuantity()) return false;
        }return true;
    }
    private void requireNoOtherDispatch(Order order,Delivery delivery){
        if(deliveries.findByOrder_OrderId(order.getOrderId()).stream().anyMatch(d->!Objects.equals(d.getDeliveryId(),delivery.getDeliveryId())&&(d.isStockIssued()||Set.of("IN_TRANSIT","DELIVERED").contains(d.getStatus())))) throw new IllegalArgumentException("Another delivery has already dispatched this order; review existing records");
    }
    public void requireDispatch(Order order,Delivery delivery,List<OrderProduct> orderLines){
        if(!confirmed(order)||"IN_TRANSIT".equals(order.getStatus()))throw new IllegalArgumentException("Order is not confirmed and ready for a new dispatch");
        requireNoOtherDispatch(order,delivery);
        if(!manufacturingReady(order,orderLines))throw new IllegalArgumentException("All manufactured furniture must pass QA and be received before dispatch");
    }
    public void synchronizeWorkOrders(Order order){
        for(var work:workOrders.findByOrder_OrderId(order.getOrderId())){
            var rows=items.findByWorkOrder_WorkOrderId(work.getWorkOrderId());
            if(!rows.isEmpty()&&rows.stream().allMatch(this::received)&&!"CANCELLED".equals(work.getStatus())){work.setStatus("COMPLETED");workOrders.save(work);}
        }
    }
    public void afterReceipt(Order order){
        synchronizeWorkOrders(order);
        if(confirmed(order)&&!"IN_TRANSIT".equals(order.getStatus())&&manufacturingReady(order,lines.findByOrderOrderId(order.getOrderId()))){order.setStatus("READY_FOR_FULFILLMENT");orders.save(order);}
    }
    public void afterDelivery(Order order,Delivery delivery){
        if(!delivery.isStockIssued())throw new IllegalArgumentException("No recorded dispatch stock issue");
        if(!confirmed(order)&&!"COMPLETED".equals(order.getStatus()))throw new IllegalArgumentException("Order requires status reconciliation before delivery completion");
        requireNoOtherDispatch(order,delivery);
        if("COMPLETED".equals(order.getStatus())&&!"DELIVERED".equals(delivery.getStatus()))throw new IllegalArgumentException("Completed order cannot return to transit");
        order.setStatus("DELIVERED".equals(delivery.getStatus())?"COMPLETED":"IN_TRANSIT");orders.save(order);
    }
    public record Review(Long orderId,String currentStatus,String proposedStatus,String explanation){}
    private Review review(Order order){
        var history=deliveries.findByOrder_OrderId(order.getOrderId());
        var dispatched=history.stream().filter(d->d.isStockIssued()||Set.of("IN_TRANSIT","DELIVERED").contains(d.getStatus())).toList();
        if(!confirmed(order)&&!"COMPLETED".equals(order.getStatus()))return new Review(order.getOrderId(),order.getStatus(),order.getStatus(),"Order not eligible for automatic reconciliation");
        if(dispatched.size()>1)return new Review(order.getOrderId(),order.getStatus(),order.getStatus(),"Multiple dispatch records: manual audit required");
        if(dispatched.size()==1){var d=dispatched.get(0);if("COMPLETED".equals(order.getStatus())&&!"DELIVERED".equals(d.getStatus()))return new Review(order.getOrderId(),order.getStatus(),order.getStatus(),"Completed order conflicts with dispatch history: manual audit required");if(!d.isStockIssued()||!Set.of("DELIVERED","IN_TRANSIT").contains(d.getStatus()))return new Review(order.getOrderId(),order.getStatus(),order.getStatus(),"Inconsistent dispatch history: manual audit required");
            return new Review(order.getOrderId(),order.getStatus(),"DELIVERED".equals(d.getStatus())?"COMPLETED":"IN_TRANSIT","Existing stock-issued delivery; no new stock movement");}
        if(Set.of("IN_PRODUCTION","CONFIRMED","READY_FOR_FULFILLMENT").contains(order.getStatus())&&manufacturingReady(order,lines.findByOrderOrderId(order.getOrderId())))return new Review(order.getOrderId(),order.getStatus(),"READY_FOR_FULFILLMENT","Manufactured quantities received; physical stock is checked at dispatch");
        return new Review(order.getOrderId(),order.getStatus(),order.getStatus(),"No sufficient evidence for a status change");
    }
    @Transactional(readOnly=true) public Review preview(Long id){return review(orders.findById(id).orElseThrow(()->new IllegalArgumentException("Order not found")));}
    @Transactional(isolation=org.springframework.transaction.annotation.Isolation.READ_COMMITTED)
    public Review reconcile(Long id){var order=lock(id);var result=review(order);if(confirmed(order)||"COMPLETED".equals(order.getStatus()))synchronizeWorkOrders(order);if(!Objects.equals(result.currentStatus(),result.proposedStatus())){order.setStatus(result.proposedStatus());orders.save(order);}return result;}
}
