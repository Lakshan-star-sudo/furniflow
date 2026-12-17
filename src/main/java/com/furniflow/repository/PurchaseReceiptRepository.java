package com.furniflow.repository;
import com.furniflow.entity.PurchaseReceipt;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface PurchaseReceiptRepository extends JpaRepository<PurchaseReceipt,Long> {
 boolean existsByPurchaseOrder_IdAndReference(Long id,String reference);
 List<PurchaseReceipt> findByPurchaseOrder_IdOrderByIdAsc(Long id);
}
