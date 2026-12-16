package com.furniflow.repository;

import com.furniflow.entity.BomItem;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface BomItemRepository extends JpaRepository<BomItem, Long> {
    List<BomItem> findByProductProductIdOrderByBomItemIdAsc(Long productId);
    void deleteByProductProductId(Long productId);
}
