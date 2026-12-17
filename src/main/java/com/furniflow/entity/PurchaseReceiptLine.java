package com.furniflow.entity;
import jakarta.persistence.*;
import java.math.BigDecimal;
@Entity @Table(name="purchase_receipt_lines",uniqueConstraints=@UniqueConstraint(name="uq_pr_line",columnNames={"receipt_id","order_line_id"}))
public class PurchaseReceiptLine {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="receipt_id",nullable=false) public PurchaseReceipt receipt;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="order_line_id",nullable=false) public PurchaseOrderLine orderLine;
 @OneToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="movement_id",nullable=false,unique=true) public StockMovement movement;
 @Column(nullable=false,precision=12,scale=3) public BigDecimal quantity;
}
