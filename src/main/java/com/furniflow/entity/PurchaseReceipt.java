package com.furniflow.entity;
import jakarta.persistence.*;
import java.time.LocalDateTime;
@Entity @Table(name="purchase_receipts",uniqueConstraints=@UniqueConstraint(name="uq_po_receipt_reference",columnNames={"purchase_order_id","reference"}))
public class PurchaseReceipt {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="purchase_order_id",nullable=false) public PurchaseOrder purchaseOrder;
 @Column(nullable=false,length=80) public String reference;
 @Column(nullable=false) public LocalDateTime receivedAt;
 @Column(nullable=false) public String receivedBy;
 @Column(length=500) public String notes;
}
