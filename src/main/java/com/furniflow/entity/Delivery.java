
package com.furniflow.entity;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "deliveries")
public class Delivery {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long deliveryId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false)
    private Order order;

    
@ManyToOne(fetch = FetchType.LAZY)
@JoinColumn(name = "driver_id")
private User driver;


    @Column(nullable = false)
    private LocalDate deliveryDate;

    @Column(nullable = false)
    private String deliveryAddress;

    @Column(nullable = false)
    private String status = "PENDING";

    // A dispatch is issued once; existing deliveries have NULL/false (historical records).
    @Column(name = "stock_issued")
    private Boolean stockIssued = false;

    public boolean isStockIssued() { return Boolean.TRUE.equals(stockIssued); }
    public void setStockIssued(boolean stockIssued) { this.stockIssued = stockIssued; }

    // Nullable for historical deliveries. These are actual server-recorded events, not scheduled dates.
    private LocalDateTime scheduledAt;
    private String scheduledBy;
    private LocalDateTime dispatchedAt;
    private String dispatchedBy;
    private LocalDateTime deliveredAt;
    private String deliveredBy;
    public LocalDateTime getScheduledAt(){return scheduledAt;}
    public String getScheduledBy(){return scheduledBy;}
    public LocalDateTime getDispatchedAt(){return dispatchedAt;}
    public String getDispatchedBy(){return dispatchedBy;}
    public LocalDateTime getDeliveredAt(){return deliveredAt;}
    public String getDeliveredBy(){return deliveredBy;}
    public void recordSchedule(String actor){if(scheduledAt==null){scheduledAt=LocalDateTime.now();scheduledBy=actor;}}
    public void recordTransition(String next,String actor){
        if(java.util.Objects.equals(status,next))return;
        if("IN_TRANSIT".equals(next)&&dispatchedAt==null){dispatchedAt=LocalDateTime.now();dispatchedBy=actor;}
        if("DELIVERED".equals(next)&&deliveredAt==null){deliveredAt=LocalDateTime.now();deliveredBy=actor;}
    }

    @Column(length=120) private String proofRecipient;
    @Column(length=500) private String proofNotes;
    public String getProofRecipient(){return proofRecipient;}
    public String getProofNotes(){return proofNotes;}
    @Column(columnDefinition="TEXT") private String proofSignaturePng;
    public String getProofSignaturePng(){return proofSignaturePng;}
    public boolean hasProofSignature(){return proofSignaturePng!=null&&!proofSignaturePng.isBlank();}
    public void recordProof(String recipient,String notes,String signaturePng){proofRecipient=recipient;proofNotes=notes;proofSignaturePng=signaturePng;}

    // Latest GPS fix only. Nullable for pre-existing deliveries.
    private Double trackingLatitude;
    private Double trackingLongitude;
    private Double trackingAccuracy;
    private Long trackingObservedMillis;
    private Long trackingReceivedMillis;
    public Double getTrackingLatitude(){return trackingLatitude;}
    public Double getTrackingLongitude(){return trackingLongitude;}
    public Double getTrackingAccuracy(){return trackingAccuracy;}
    public Long getTrackingObservedMillis(){return trackingObservedMillis;}
    public Long getTrackingReceivedMillis(){return trackingReceivedMillis;}
    public void recordLocation(double latitude,double longitude,double accuracy,long observed,long received){
        trackingLatitude=latitude;trackingLongitude=longitude;trackingAccuracy=accuracy;
        trackingObservedMillis=observed;trackingReceivedMillis=received;
    }
    public void clearLocation(){trackingLatitude=null;trackingLongitude=null;trackingAccuracy=null;trackingObservedMillis=null;trackingReceivedMillis=null;}

    public Delivery() {
    }

    public Long getDeliveryId() {
        return deliveryId;
    }

    public void setDeliveryId(Long deliveryId) {
        this.deliveryId = deliveryId;
    }

    public Order getOrder() {
        return order;
    }

    public void setOrder(Order order) {
        this.order = order;
    }

    public LocalDate getDeliveryDate() {
        return deliveryDate;
    }

    public void setDeliveryDate(LocalDate deliveryDate) {
        this.deliveryDate = deliveryDate;
    }

    public String getDeliveryAddress() {
        return deliveryAddress;
    }

    public void setDeliveryAddress(String deliveryAddress) {
        this.deliveryAddress = deliveryAddress;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
        if (!"IN_TRANSIT".equals(status)) clearLocation();
    }


public User getDriver() {
    return driver;
}

public void setDriver(User driver) {
    this.driver = driver;
}


}
