package com.furniflow.service;

import com.furniflow.entity.*;
import com.furniflow.exception.ResourceNotFoundException;
import com.furniflow.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDate;
import java.util.*;

@Service
public class ManufacturingPlanService {
    private final OrderRepository orders;
    private final OrderProductRepository lines;
    private final WorkOrderRepository workOrders;
    private final WorkOrderItemRepository workItems;
    private final ProductionRoutingService routing;
    private final JobRepository jobs;
    private final ProductionStageRepository stages;
    public ManufacturingPlanService(OrderRepository orders, OrderProductRepository lines,
       WorkOrderRepository workOrders, WorkOrderItemRepository workItems, ProductionRoutingService routing, JobRepository jobs, ProductionStageRepository stages) {
       this.orders=orders;this.lines=lines;this.workOrders=workOrders;this.workItems=workItems;this.routing=routing;this.jobs=jobs;this.stages=stages;
    }
    public record PlanResult(Long workOrderId, Long orderId, int plannedFurnitureLines, String status) {}

    @Transactional(isolation = org.springframework.transaction.annotation.Isolation.READ_COMMITTED)
    public PlanResult plan(Long orderId) {
        Order order=orders.findByIdForUpdate(orderId).orElseThrow(()->
             new ResourceNotFoundException("Sales order not found"));
        if(!"CONFIRMED".equals(order.getStatus()))
             throw new IllegalArgumentException("Confirm the sales order before planning manufacturing");
        if(workOrders.existsByOrder_OrderId(orderId))
             throw new IllegalArgumentException("A work order already exists for this sales order");
        var manufactured=lines.findByOrderOrderId(orderId).stream()
             .filter(l->l.getProduct().getProductType()==ProductType.MANUFACTURED).toList();
        if(manufactured.isEmpty())
             throw new IllegalArgumentException("No manufactured furniture lines: resale items are fulfilled from stock");
        Map<Long,List<String>> templates=new HashMap<>();
        for(var line:manufactured){
            if(line.getQuantity()==null||line.getQuantity()<1) throw new IllegalArgumentException("Invalid manufacturing quantity");
            templates.computeIfAbsent(line.getProduct().getProductId(),routing::required);
        }
        WorkOrder work=new WorkOrder();work.setManagedRouting(true);work.setOrder(order);work.setStatus("PENDING");
        work.setCreatedDate(LocalDate.now());
        work.setPlannedCompletionDate(order.getRequiredDate().isBefore(LocalDate.now())?LocalDate.now():order.getRequiredDate());
        workOrders.saveAndFlush(work);
        for(var line:manufactured){
            WorkOrderItem item=new WorkOrderItem();item.setWorkOrder(work);
            item.setOrderProduct(line);item.setQuantity(line.getQuantity());item.setStatus("PENDING");
            workItems.saveAndFlush(item);
            Job job=new Job();job.setWorkOrderItem(item);job.setJobName(line.getProduct().getProductName()+" manufacturing");
            job.setStartDate(LocalDate.now());job.setStatus("PENDING");jobs.saveAndFlush(job);
            for(String name:templates.get(line.getProduct().getProductId())){
                ProductionStage step=new ProductionStage();step.setJob(job);step.setStageName(name);step.setStatus("PENDING");stages.saveAndFlush(step);
            }
        }
        order.setStatus("IN_PRODUCTION");orders.save(order);
        return new PlanResult(work.getWorkOrderId(),orderId,manufactured.size(),work.getStatus());
    }
}
