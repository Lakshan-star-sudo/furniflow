package com.furniflow.repository;

import com.furniflow.entity.QualityCheck;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import org.springframework.data.jpa.repository.Query;
import java.util.List;

@Repository
public interface QualityCheckRepository
        extends JpaRepository<QualityCheck, Long> {

    List<QualityCheck> findByProductionStage_StageId(Long stageId);

    @Query("SELECT COUNT(q) FROM QualityCheck q WHERE q.productionStage.job.workOrderItem.workOrderItemId = :id AND LOWER(TRIM(q.productionStage.stageName)) IN ('final inspection','final quality inspection','final quality','final qc') AND q.remarks LIKE '[Final QC:%'")
    long countFinalChecklistInspections(@org.springframework.data.repository.query.Param("id") Long id);

@Query("""
        SELECT q.result, COUNT(q)
        FROM QualityCheck q
        GROUP BY q.result
        """)
List<Object[]> countQualityChecksByResult();
}