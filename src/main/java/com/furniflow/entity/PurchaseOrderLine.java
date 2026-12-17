package com.furniflow.entity;
import jakarta.persistence.*;
import java.math.BigDecimal;
@Entity @Table(name="purchase_order_lines",uniqueConstraints=@UniqueConstraint(name="uq_po_line_material",columnNames={"purchase_order_id","material_id"}))
public class PurchaseOrderLine {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="purchase_order_id",nullable=false) public PurchaseOrder purchaseOrder;
 @Column(name="material_id",nullable=false) public Long materialId;
 @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="material_id",insertable=false,updatable=false) private Material material;
 @Column(nullable=false) public String materialName;
 @Column(nullable=false) public String unit;
 @Column(nullable=false,precision=12,scale=3) public BigDecimal quantity;
 @Column(nullable=false,precision=12,scale=3) public BigDecimal receivedQuantity=BigDecimal.ZERO;
 @Column(nullable=false,precision=10,scale=2) public BigDecimal unitPrice;
}
