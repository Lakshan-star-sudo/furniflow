
package com.furniflow.repository;

import com.furniflow.entity.Delivery;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import org.springframework.data.jpa.repository.Query;
import java.util.List;
import java.util.Optional;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.repository.query.Param;



@Repository
public interface DeliveryRepository extends JpaRepository<Delivery, Long> {

    List<Delivery> findByOrder_OrderId(Long orderId);

List<Delivery> findByDriver_UserId(Long driverId);

    List<Delivery> findByStatus(String status);

    boolean existsByOrder_OrderId(Long orderId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select d from Delivery d where d.deliveryId = :id")
    Optional<Delivery> findByIdForUpdate(@Param("id") Long id);

@Query("""
        SELECT d.status, COUNT(d)
        FROM Delivery d
        GROUP BY d.status
        """)
List<Object[]> countDeliveriesByStatus();


}
