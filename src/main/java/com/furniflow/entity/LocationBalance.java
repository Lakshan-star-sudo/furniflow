package com.furniflow.entity;
import jakarta.persistence.*;
@Entity @Table(name="location_balances",uniqueConstraints=@UniqueConstraint(name="uk_location_product",columnNames={"product_id","location_key"}))
public class LocationBalance {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="product_id",nullable=false) public Product product;
 @Column(name="location_key",nullable=false,length=40) public String locationKey;
 @Column(nullable=false) public int quantity;
}
