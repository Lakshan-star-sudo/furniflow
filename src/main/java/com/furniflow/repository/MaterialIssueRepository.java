package com.furniflow.repository;

import com.furniflow.entity.MaterialIssue;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface MaterialIssueRepository extends JpaRepository<MaterialIssue,Long> {
    Optional<MaterialIssue> findByWorkOrderWorkOrderId(Long workOrderId);
    boolean existsByWorkOrderWorkOrderId(Long workOrderId);
}
