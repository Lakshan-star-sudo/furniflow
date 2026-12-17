package com.furniflow.repository;

import com.furniflow.entity.QualityRework;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface QualityReworkRepository extends JpaRepository<QualityRework,Long> {
    List<QualityRework> findByStage_StageIdOrderByReworkIdDesc(Long stageId);
    Optional<QualityRework> findByFailedCheck_QualityCheckId(Long checkId);
}
