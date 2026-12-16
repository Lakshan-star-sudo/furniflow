package com.furniflow.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "quotations")
public class Quotation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long quotationId;

    @Column(nullable = false)
    private LocalDate quotationDate;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String furnitureDetails;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal estimatedPrice;

    @Column(nullable = false)
    private LocalDate validUntil;

    @Column(nullable = false)
    private String status;

    // Optional reference image and commercial terms for richer furniture proposals.
    @Column(length = 1200)
    private String referenceImage;

    @Column(columnDefinition = "TEXT")
    private String termsAndConditions;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_id", nullable = false)
    private Customer customer;

    public String getReferenceImage() { return referenceImage; }
    public void setReferenceImage(String referenceImage) { this.referenceImage = referenceImage; }
    public String getTermsAndConditions() { return termsAndConditions; }
    public void setTermsAndConditions(String termsAndConditions) { this.termsAndConditions = termsAndConditions; }

    @Column(length=20) private String fulfillmentMethod;
    @Column(precision=12,scale=2) private BigDecimal deliveryCharge;
    public String getFulfillmentMethod(){return fulfillmentMethod;}
    public void setFulfillmentMethod(String v){fulfillmentMethod=v;}
    public BigDecimal getDeliveryCharge(){return deliveryCharge;}
    public void setDeliveryCharge(BigDecimal v){deliveryCharge=v;}
    @ElementCollection(fetch=FetchType.EAGER)
    @CollectionTable(name="quotation_lines",joinColumns=@JoinColumn(name="quotation_id"))
    @OrderColumn(name="line_index")
    private java.util.List<QuotationLine> lines = new java.util.ArrayList<>();
    public java.util.List<QuotationLine> getLines(){return lines;}
    public void setLines(java.util.List<QuotationLine> v){lines=v;}
    public Quotation() {
    }

    public Long getQuotationId() {
        return quotationId;
    }

    public void setQuotationId(Long quotationId) {
        this.quotationId = quotationId;
    }

    public LocalDate getQuotationDate() {
        return quotationDate;
    }

    public void setQuotationDate(LocalDate quotationDate) {
        this.quotationDate = quotationDate;
    }

    public String getFurnitureDetails() {
        return furnitureDetails;
    }

    public void setFurnitureDetails(String furnitureDetails) {
        this.furnitureDetails = furnitureDetails;
    }

    public BigDecimal getEstimatedPrice() {
        return estimatedPrice;
    }

    public void setEstimatedPrice(BigDecimal estimatedPrice) {
        this.estimatedPrice = estimatedPrice;
    }

    public LocalDate getValidUntil() {
        return validUntil;
    }

    public void setValidUntil(LocalDate validUntil) {
        this.validUntil = validUntil;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Customer getCustomer() {
        return customer;
    }

    public void setCustomer(Customer customer) {
        this.customer = customer;
    }
}