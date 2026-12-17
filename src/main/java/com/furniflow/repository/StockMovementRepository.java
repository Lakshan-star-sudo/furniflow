
package com.furniflow.repository;

import com.furniflow.entity.StockMovement;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface StockMovementRepository
        extends JpaRepository<StockMovement, Long> {
        boolean existsByMaterial_MaterialId(Long materialId); 
    List<StockMovement> findByMaterialIssueIssueIdOrderByMovementIdAsc(Long issueId);
    boolean existsByWorkOrderItemWorkOrderWorkOrderIdAndMovementType(Long workOrderId, String movementType);
    List<StockMovement> findByMaterial_MaterialIdOrderByMovementDateDesc(
            Long materialId);
}
