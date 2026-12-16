
package com.furniflow.repository;

import com.furniflow.entity.WorkOrder;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface WorkOrderRepository extends JpaRepository<WorkOrder, Long> {

    boolean existsByOrder_OrderId(Long orderId);
    List<WorkOrder> findByOrder_OrderId(Long orderId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT w FROM WorkOrder w WHERE w.workOrderId = :id")
    Optional<WorkOrder> findByIdForUpdate(@Param("id") Long id);


    @Query("""
            SELECT w.status, COUNT(w)
            FROM WorkOrder w
            GROUP BY w.status
            """)
    List<Object[]> countWorkOrdersByStatus();
}
