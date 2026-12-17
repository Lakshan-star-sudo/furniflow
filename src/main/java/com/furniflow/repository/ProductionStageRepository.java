package com.furniflow.repository;

import com.furniflow.entity.ProductionStage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ProductionStageRepository
        extends JpaRepository<ProductionStage, Long> {

    List<ProductionStage> findByJob_JobId(Long jobId);
    @Query("select s.job.workOrderItem.workOrder.order.orderId from ProductionStage s where s.stageId = :id")
    Optional<Long> findOrderIdForStage(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM ProductionStage s WHERE s.stageId = :id")
    Optional<ProductionStage> findByIdForInspection(@Param("id") Long id);

}