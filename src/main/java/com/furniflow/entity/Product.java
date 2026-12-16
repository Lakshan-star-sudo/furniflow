package com.furniflow.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "products")
public class Product {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long productId;

    @Column(nullable = false)
    private String productName;

    private String category;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal standardPrice;

    @Column(nullable = false)
    private Integer stockQuantity = 0;

    private String image;

    // Existing products default to manufactured without changing historical records.
    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private ProductType productType = ProductType.MANUFACTURED;

    public ProductType getProductType() {
        return productType == null ? ProductType.MANUFACTURED : productType;
    }

    public void setProductType(ProductType productType) {
        this.productType = productType == null ? ProductType.MANUFACTURED : productType;
    }

    // Optional furniture specifications; dimensions are in centimeters.
    private BigDecimal widthCm;
    private BigDecimal depthCm;
    private BigDecimal heightCm;
    private String primaryMaterial;
    private String finish;
    private String colour;
    private String warranty;

    public BigDecimal getWidthCm() {return widthCm;}
    public void setWidthCm(BigDecimal v) {widthCm=v;}
    public BigDecimal getDepthCm() {return depthCm;}
    public void setDepthCm(BigDecimal v) {depthCm=v;}
    public BigDecimal getHeightCm() {return heightCm;}
    public void setHeightCm(BigDecimal v) {heightCm=v;}
    public String getPrimaryMaterial() {return primaryMaterial;}
    public void setPrimaryMaterial(String v) {primaryMaterial=v;}
    public String getFinish() {return finish;}
    public void setFinish(String v) {finish=v;}
    public String getColour() {return colour;}
    public void setColour(String v) {colour=v;}
    public String getWarranty() {return warranty;}
    public void setWarranty(String v) {warranty=v;}

    public Product() {
    }

    public Long getProductId() {
        return productId;
    }

    public void setProductId(Long productId) {
        this.productId = productId;
    }

    public String getProductName() {
        return productName;
    }

    public void setProductName(String productName) {
        this.productName = productName;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public BigDecimal getStandardPrice() {
        return standardPrice;
    }

    public void setStandardPrice(BigDecimal standardPrice) {
        this.standardPrice = standardPrice;
    }

    public Integer getStockQuantity() {
        return stockQuantity;
    }

    public void setStockQuantity(Integer stockQuantity) {
        this.stockQuantity = stockQuantity;
    }

    public String getImage() {
        return image;
    }

    public void setImage(String image) {
        this.image = image;
    }
}