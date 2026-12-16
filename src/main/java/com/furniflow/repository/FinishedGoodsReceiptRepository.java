package com.furniflow.repository;

import com.furniflow.entity.FinishedGoodsReceipt;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.util.List;
public interface FinishedGoodsReceiptRepository extends JpaRepository<FinishedGoodsReceipt,Long> {
    boolean existsByWorkOrderItem_WorkOrderItemId(Long id);
    java.util.Optional<FinishedGoodsReceipt> findByWorkOrderItem_WorkOrderItemId(Long id);
    @Query("SELECT r.workOrderItem.workOrderItemId FROM FinishedGoodsReceipt r")
    List<Long> findReceivedWorkItemIds();
}
