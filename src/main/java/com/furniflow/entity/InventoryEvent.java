package com.furniflow.entity;
import jakarta.persistence.*;
import java.time.LocalDateTime;
@Entity @Table(name="inventory_events")
public class InventoryEvent {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
 public Long productId; public Long orderId;
 @Column(length=40) public String sourceLocation;
 @Column(length=40) public String targetLocation;
 @Column(nullable=false) public int quantity;
 @Column(nullable=false,length=30) public String action;
 @Column(nullable=false) public LocalDateTime recordedAt;
 @Column(length=255) public String actor;
 @Column(length=500) public String notes;
}
