package com.furniflow.repository;
import com.furniflow.entity.StockReservation;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface StockReservationRepository extends JpaRepository<StockReservation,Long> {
 List<StockReservation> findByProduct_ProductIdAndStatus(Long id,String status);
 List<StockReservation> findByOrder_OrderId(Long id);
 Optional<StockReservation> findByOrder_OrderIdAndProduct_ProductId(Long order,Long product);
}
