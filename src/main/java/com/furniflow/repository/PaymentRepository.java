
package com.furniflow.repository;

import com.furniflow.entity.Payment;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;

@Repository
public interface PaymentRepository extends JpaRepository<Payment, Long> {

    List<Payment> findByInvoice_InvoiceId(Long invoiceId);

    boolean existsByInvoice_InvoiceId(Long invoiceId);

    @Query("""
            SELECT COALESCE(SUM(p.amount), 0)
            FROM Payment p
            """)
    BigDecimal getTotalPaymentsReceived();
}
