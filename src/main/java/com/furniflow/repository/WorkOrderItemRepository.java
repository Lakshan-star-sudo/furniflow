package com.furniflow.repository;

import com.furniflow.entity.WorkOrderItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface WorkOrderItemRepository
        extends JpaRepository<WorkOrderItem, Long> {

    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @org.springframework.data.jpa.repository.Query("SELECT w FROM WorkOrderItem w WHERE w.workOrderItemId = :id")
    java.util.Optional<WorkOrderItem> findByIdForQualityHandoff(@org.springframework.data.repository.query.Param("id") Long id);

    @org.springframework.data.jpa.repository.Query("select w.workOrder.order.orderId from WorkOrderItem w where w.workOrderItemId = :id")
    java.util.Optional<Long> findOrderIdForItem(@org.springframework.data.repository.query.Param("id") Long id);
    List<WorkOrderItem> findByWorkOrder_WorkOrderId(Long workOrderId);

    List<WorkOrderItem> findByOrderProduct_OrderProductId(Long orderProductId);
}