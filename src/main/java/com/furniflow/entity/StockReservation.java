package com.furniflow.entity;
import jakarta.persistence.*;
@Entity @Table(name="stock_reservations",uniqueConstraints=@UniqueConstraint(name="uk_res_order_product",columnNames={"order_id","product_id"}))
public class StockReservation {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="order_id",nullable=false) public Order order;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="product_id",nullable=false) public Product product;
 @Column(nullable=false,length=40) public String locationKey;
 @Column(nullable=false) public int quantity;
 @Column(nullable=false,length=20) public String status;
}
