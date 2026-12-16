package com.furniflow.repository;
import com.furniflow.entity.PurchaseOrder;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.util.*;
public interface PurchaseOrderRepository extends JpaRepository<PurchaseOrder,Long> {
 @Lock(LockModeType.PESSIMISTIC_WRITE) @Query("select p from PurchaseOrder p where p.id=:id")
 Optional<PurchaseOrder> lock(@Param("id") Long id);
 List<PurchaseOrder> findByWorkOrder_WorkOrderId(Long workOrderId);
 List<PurchaseOrder> findAllByOrderByIdDesc();
}
