package com.furniflow.entity;
import jakarta.persistence.*;
import java.time.*;
@Entity @Table(name="purchase_orders")
public class PurchaseOrder {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="supplier_id",nullable=false) public Supplier supplier;
 @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="work_order_id") public WorkOrder workOrder;
 @Column(nullable=false,length=24) public String status;
 @Column(nullable=false) public LocalDate createdDate;
 public LocalDate expectedDate;
 @Column(nullable=false,length=255) public String createdBy;
 public LocalDateTime approvedAt;
 public String approvedBy;
 public LocalDateTime cancelledAt;
 public String cancelledBy;
 @Column(length=500) public String notes;
}
