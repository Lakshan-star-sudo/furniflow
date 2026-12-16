package com.furniflow.repository;

import com.furniflow.entity.Showroom;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ShowroomRepository extends JpaRepository<Showroom, Long> {
 @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
 @org.springframework.data.jpa.repository.Query("select l from Showroom l where l.showroomId = :id")
 java.util.Optional<Showroom> findByIdForUpdate(@org.springframework.data.repository.query.Param("id") Long id);
}