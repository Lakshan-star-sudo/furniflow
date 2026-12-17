
package com.furniflow.repository;

import com.furniflow.entity.ProductStockMovement;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ProductStockMovementRepository
        extends JpaRepository<ProductStockMovement, Long> {

    List<ProductStockMovement>
            findByProduct_ProductIdOrderByMovementDateDesc(Long productId);

    boolean existsByProduct_ProductId(Long productId);
}
