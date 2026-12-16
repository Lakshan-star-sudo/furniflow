package com.furniflow.repository;

import com.furniflow.entity.Material;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.Query;
import java.util.List;

public interface MaterialRepository extends JpaRepository<Material, Long> {

@Lock(LockModeType.PESSIMISTIC_WRITE)
@Query("SELECT m FROM Material m WHERE m.materialId = :id")
Optional<Material> findByIdForUpdate(@Param("id") Long id);

@Query("""
    SELECT m FROM Material m
    WHERE m.quantityInStock <= m.minimumStockLevel
    AND m.status = 'ACTIVE'
    """)
List<Material> findLowStockMaterials();

}