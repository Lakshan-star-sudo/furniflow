package com.furniflow.repository;
import com.furniflow.entity.InventoryEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface InventoryEventRepository extends JpaRepository<InventoryEvent,Long> {
 List<InventoryEvent> findByOrderIdOrderByIdAsc(Long orderId);
 List<InventoryEvent> findTop100ByOrderByIdDesc();
}
