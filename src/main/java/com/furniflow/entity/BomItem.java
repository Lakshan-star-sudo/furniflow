package com.furniflow.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "bill_of_material_items", uniqueConstraints = @UniqueConstraint(columnNames = {"product_id", "material_id"}))
public class BomItem {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long bomItemId;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "material_id", nullable = false)
    private Material material;
    @Column(nullable = false, precision = 16, scale = 3)
    private BigDecimal quantityPerUnit;
    public Long getBomItemId(){return bomItemId;}
    public Product getProduct(){return product;}
    public void setProduct(Product p){product=p;}
    public Material getMaterial(){return material;}
    public void setMaterial(Material m){material=m;}
    public BigDecimal getQuantityPerUnit(){return quantityPerUnit;}
    public void setQuantityPerUnit(BigDecimal q){quantityPerUnit=q;}
}
