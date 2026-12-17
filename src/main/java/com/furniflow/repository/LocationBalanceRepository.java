package com.furniflow.repository;
import com.furniflow.entity.LocationBalance;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface LocationBalanceRepository extends JpaRepository<LocationBalance,Long> {
 List<LocationBalance> findByProduct_ProductId(Long id);
 Optional<LocationBalance> findByProduct_ProductIdAndLocationKey(Long id,String location);
 boolean existsByLocationKeyAndQuantityGreaterThan(String location,int quantity);
}
