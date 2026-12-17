package com.furniflow.repository;

import com.furniflow.entity.Warehouse;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WarehouseRepository extends JpaRepository<Warehouse, Long> {
 @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
 @org.springframework.data.jpa.repository.Query("select l from Warehouse l where l.warehouseId = :id")
 java.util.Optional<Warehouse> findByIdForUpdate(@org.springframework.data.repository.query.Param("id") Long id);
}