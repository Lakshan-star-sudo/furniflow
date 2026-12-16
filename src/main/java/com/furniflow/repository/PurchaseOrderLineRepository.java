package com.furniflow.repository;
import com.furniflow.entity.PurchaseOrderLine;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.util.*;
public interface PurchaseOrderLineRepository extends JpaRepository<PurchaseOrderLine,Long> {
 List<PurchaseOrderLine> findByPurchaseOrder_IdOrderByIdAsc(Long id);
 @Query("select l from PurchaseOrderLine l where l.purchaseOrder.status in ('APPROVED','PARTIALLY_RECEIVED')")
 List<PurchaseOrderLine> openLines();
 @Query("select l from PurchaseOrderLine l where l.purchaseOrder.workOrder.workOrderId=:id and l.purchaseOrder.status in ('APPROVED','PARTIALLY_RECEIVED')")
 List<PurchaseOrderLine> openLinesForWork(@Param("id") Long id);
}
