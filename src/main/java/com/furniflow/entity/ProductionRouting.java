package com.furniflow.entity;
import jakarta.persistence.*;
@Entity
@Table(name="production_routings")
public class ProductionRouting {
    @Id private Long productId;
    @Column(nullable=false,length=4000) private String operations;
    public Long getProductId(){return productId;}
    public void setProductId(Long id){productId=id;}
    public String getOperations(){return operations;}
    public void setOperations(String value){operations=value;}
}
