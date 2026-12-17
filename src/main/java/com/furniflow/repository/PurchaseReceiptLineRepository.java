package com.furniflow.repository;
import com.furniflow.entity.PurchaseReceiptLine;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.util.*;
public interface PurchaseReceiptLineRepository extends JpaRepository<PurchaseReceiptLine,Long> {
 @Query("select l from PurchaseReceiptLine l join fetch l.orderLine join fetch l.movement where l.receipt.id=:id order by l.id")
 List<PurchaseReceiptLine> findByReceipt_IdOrderByIdAsc(@Param("id") Long id);
}
