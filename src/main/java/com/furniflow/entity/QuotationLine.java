package com.furniflow.entity;
import jakarta.persistence.*;
import java.math.BigDecimal;
@Embeddable
public class QuotationLine {
    @Column(nullable=false) private Long productId;
    @Column(nullable=false) private Integer quantity;
    @Column(nullable=false,precision=10,scale=2) private BigDecimal unitPrice;
    @Column(columnDefinition="TEXT") private String customDetails;
    public Long getProductId(){return productId;} public void setProductId(Long v){productId=v;}
    public Integer getQuantity(){return quantity;} public void setQuantity(Integer v){quantity=v;}
    public BigDecimal getUnitPrice(){return unitPrice;} public void setUnitPrice(BigDecimal v){unitPrice=v;}
    public String getCustomDetails(){return customDetails;} public void setCustomDetails(String v){customDetails=v;}
}
