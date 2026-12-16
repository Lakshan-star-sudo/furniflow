package com.furniflow.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "finished_goods_receipts", uniqueConstraints =
    @UniqueConstraint(name = "uk_fg_work_item", columnNames = "work_order_item_id"))
public class FinishedGoodsReceipt {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long receiptId;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "work_order_item_id", nullable = false, unique = true)
    private WorkOrderItem workOrderItem;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "movement_id", nullable = false)
    private ProductStockMovement movement;
    private LocalDateTime receivedAt;
    private String receivedBy;
    public Long getReceiptId(){return receiptId;}
    public WorkOrderItem getWorkOrderItem(){return workOrderItem;}
    public void setWorkOrderItem(WorkOrderItem x){workOrderItem=x;}
    public ProductStockMovement getMovement(){return movement;}
    public void setMovement(ProductStockMovement x){movement=x;}
    public LocalDateTime getReceivedAt(){return receivedAt;}
    public void setReceivedAt(LocalDateTime x){receivedAt=x;}
    public String getReceivedBy(){return receivedBy;}
    public void setReceivedBy(String x){receivedBy=x;}
}
