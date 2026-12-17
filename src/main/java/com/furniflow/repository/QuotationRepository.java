package com.furniflow.repository;

import com.furniflow.entity.Quotation;
import org.springframework.data.jpa.repository.JpaRepository;

public interface QuotationRepository extends JpaRepository<Quotation, Long> {
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @org.springframework.data.jpa.repository.Query("select q from Quotation q where q.quotationId=:id")
    java.util.Optional<Quotation> findByIdForUpdate(@org.springframework.data.repository.query.Param("id") Long id);

}