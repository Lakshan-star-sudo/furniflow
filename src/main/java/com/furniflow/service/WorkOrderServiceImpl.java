
package com.furniflow.service;

import com.furniflow.entity.Order;
import com.furniflow.entity.WorkOrder;
import com.furniflow.entity.WorkOrderItem;
import com.furniflow.entity.OrderProduct;
import com.furniflow.entity.ProductType;
import com.furniflow.exception.ResourceNotFoundException;
import com.furniflow.repository.OrderRepository;
import com.furniflow.repository.OrderProductRepository;
import com.furniflow.repository.WorkOrderItemRepository;
import com.furniflow.repository.WorkOrderRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
public class WorkOrderServiceImpl implements WorkOrderService {

    private final WorkOrderRepository workOrderRepository;
    private final OrderRepository orderRepository;
    private final OrderProductRepository orderProductRepository;
    private final WorkOrderItemRepository workOrderItemRepository;

    public WorkOrderServiceImpl(
            WorkOrderRepository workOrderRepository,
            OrderRepository orderRepository,
            OrderProductRepository orderProductRepository,
            WorkOrderItemRepository workOrderItemRepository) {
        this.workOrderRepository = workOrderRepository;
        this.orderRepository = orderRepository;
        this.orderProductRepository = orderProductRepository;
        this.workOrderItemRepository = workOrderItemRepository;
    }

    @Override
    @Transactional
    public WorkOrder createWorkOrder(WorkOrder workOrder, Long orderId) {

        if (orderId == null) {
            throw new IllegalArgumentException("Order ID is required");
        }

        Order order = orderRepository.findByIdForUpdate(orderId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Order not found with ID: " + orderId));

        if(workOrderRepository.findByOrder_OrderId(orderId).stream().anyMatch(WorkOrder::isManagedRouting))
            throw new IllegalArgumentException("This order already has a managed manufacturing plan");

        LocalDate today = LocalDate.now();

        if (workOrder.getCreatedDate() == null) {
            workOrder.setCreatedDate(today);
        }

        if (workOrder.getPlannedCompletionDate() == null) {
            throw new IllegalArgumentException(
                    "Planned completion date is required");
        }

        if (workOrder.getPlannedCompletionDate()
                .isBefore(workOrder.getCreatedDate())) {
            throw new IllegalArgumentException(
                    "Planned completion date cannot be before created date");
        }

        if (workOrder.getStatus() == null ||
                workOrder.getStatus().isBlank()) {
            workOrder.setStatus("PENDING");
        }

        workOrder.setManagedRouting(false);
        workOrder.setWorkOrderId(null);
        workOrder.setOrder(order);

        WorkOrder saved = workOrderRepository.save(workOrder);
        populateItemsInternal(saved);
        return saved;
    }

    /**
     * Allocate remaining ordered quantities of manufactured products to this work
     * order. Idempotent for existing items; serialized using order-product locks.
     * Does not alter finished or in-progress work order allocations.
     */
    private int populateItemsInternal(WorkOrder workOrder) {
        int added = 0;
        List<OrderProduct> lines = orderProductRepository.findByOrderOrderId(
                workOrder.getOrder().getOrderId());
        // Stable lock ordering reduces deadlock risk if multiple WOs compete for lines.
        for (Long id : lines.stream().map(OrderProduct::getOrderProductId).sorted().toList()) {
            OrderProduct line = orderProductRepository.findByIdForUpdate(id)
                    .orElseThrow(() -> new ResourceNotFoundException("Order item not found: " + id));
            if (line.getProduct().getProductType() != ProductType.MANUFACTURED) continue;
            int existing = workOrderItemRepository.findByOrderProduct_OrderProductId(id)
                    .stream().mapToInt(WorkOrderItem::getQuantity).sum();
            int remaining = line.getQuantity() - existing;
            if (remaining <= 0) continue;
            WorkOrderItem item = new WorkOrderItem();
            item.setWorkOrder(workOrder);
            item.setOrderProduct(line);
            item.setQuantity(remaining);
            item.setStatus("PENDING");
            workOrderItemRepository.save(item);
            added++;
        }
        return added;
    }

    @Override
    @Transactional
    public int populateMissingItems(Long workOrderId) {
        WorkOrder workOrder = workOrderRepository.findByIdForUpdate(workOrderId)
                .orElseThrow(() -> new ResourceNotFoundException("Work order not found: " + workOrderId));
        if(workOrder.isManagedRouting())throw new IllegalArgumentException("Managed plans cannot be populated manually");
        if (!"PENDING".equalsIgnoreCase(workOrder.getStatus())) {
            throw new IllegalArgumentException("Only pending work orders can populate missing items");
        }
        return populateItemsInternal(workOrder);
    }

    @Override
    @Transactional(readOnly = true)
    public List<WorkOrder> getAllWorkOrders() {
        return workOrderRepository.findAll();
    }

    @Override
    @Transactional(readOnly = true)
    public WorkOrder getWorkOrderById(Long workOrderId) {
        return workOrderRepository.findById(workOrderId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Work order not found with ID: " + workOrderId));
    }

    @Override
    @Transactional
    public WorkOrder updateWorkOrder(
            Long workOrderId, WorkOrder updatedWorkOrder) {

        WorkOrder existing = getWorkOrderById(workOrderId);
        if(existing.isManagedRouting())throw new IllegalArgumentException("Managed plans are controlled in Production Workspace");

        if (updatedWorkOrder.getPlannedCompletionDate() != null) {
            existing.setPlannedCompletionDate(
                    updatedWorkOrder.getPlannedCompletionDate());
        }

        if (updatedWorkOrder.getStatus() != null &&
                !updatedWorkOrder.getStatus().isBlank()) {
            existing.setStatus(updatedWorkOrder.getStatus());
        }

        if (existing.getPlannedCompletionDate()
                .isBefore(existing.getCreatedDate())) {
            throw new IllegalArgumentException(
                    "Planned completion date cannot be before created date");
        }

        return workOrderRepository.save(existing);
    }

    @Override
    @Transactional
    public void deleteWorkOrder(Long workOrderId) {

        WorkOrder existing = getWorkOrderById(workOrderId);
        if(existing.isManagedRouting())throw new IllegalArgumentException("Managed plans are controlled in Production Workspace");

        if (!"PENDING".equals(existing.getStatus()))
            throw new IllegalArgumentException("Only pending work orders can be removed");
        workOrderRepository.delete(existing);
    }
}
