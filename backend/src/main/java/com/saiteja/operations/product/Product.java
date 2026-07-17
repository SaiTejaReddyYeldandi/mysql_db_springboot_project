package com.saiteja.operations.product;

import java.math.BigDecimal;
import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

@Entity
@Table(name = "application_products")
public class Product {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "external_barcode", nullable = false, unique = true, length = 14)
    private String externalBarcode;

    @Column(name = "product_name", nullable = false, length = 500)
    private String productName;

    @Column(length = 500)
    private String brand;

    @Column(name = "primary_category", length = 255)
    private String primaryCategory;

    @Column(name = "quantity_description", length = 100)
    private String quantityDescription;

    @Column(name = "nutrition_grade", length = 1)
    private String nutritionGrade;

    @Column(name = "unit_price", nullable = false, precision = 10, scale = 2)
    private BigDecimal unitPrice;

    @Column(name = "inventory_quantity", nullable = false)
    private Integer inventoryQuantity;

    @Enumerated(EnumType.STRING)
    @Column(name = "product_status", nullable = false, length = 20)
    private ProductStatus status;

    @Column(name = "source_system", nullable = false, length = 50)
    private String sourceSystem;

    @Column(name = "source_updated_at")
    private Instant sourceUpdatedAt;

    @Column(name = "synchronized_at", nullable = false)
    private Instant synchronizedAt;

    @Version
    @Column(nullable = false)
    private Long version;

    @Column(name = "created_at", nullable = false, insertable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false, insertable = false, updatable = false)
    private Instant updatedAt;

    protected Product() {
    }

    public static Product create(String externalBarcode, String productName, String brand,
                                 String primaryCategory, String quantityDescription,
                                 String nutritionGrade, BigDecimal unitPrice,
                                 Integer inventoryQuantity, Instant now) {
        var product = new Product();
        product.externalBarcode = externalBarcode;
        product.productName = productName;
        product.brand = brand;
        product.primaryCategory = primaryCategory;
        product.quantityDescription = quantityDescription;
        product.nutritionGrade = nutritionGrade;
        product.unitPrice = unitPrice;
        product.inventoryQuantity = inventoryQuantity;
        product.status = ProductStatus.ACTIVE;
        product.sourceSystem = "portfolio-api";
        product.sourceUpdatedAt = now;
        product.synchronizedAt = now;
        return product;
    }

    public void updateDetails(String productName, String brand, String primaryCategory,
                              String quantityDescription, String nutritionGrade,
                              BigDecimal unitPrice, Instant now) {
        this.productName = productName;
        this.brand = brand;
        this.primaryCategory = primaryCategory;
        this.quantityDescription = quantityDescription;
        this.nutritionGrade = nutritionGrade;
        this.unitPrice = unitPrice;
        this.sourceUpdatedAt = now;
        this.synchronizedAt = now;
    }

    public void changeStatus(ProductStatus status, Instant now) {
        this.status = status;
        this.sourceUpdatedAt = now;
        this.synchronizedAt = now;
    }

    public void setInventoryQuantity(Integer inventoryQuantity, Instant now) {
        this.inventoryQuantity = inventoryQuantity;
        this.sourceUpdatedAt = now;
        this.synchronizedAt = now;
    }

    public Long getId() {
        return id;
    }

    public String getExternalBarcode() {
        return externalBarcode;
    }

    public String getProductName() {
        return productName;
    }

    public String getBrand() {
        return brand;
    }

    public String getPrimaryCategory() {
        return primaryCategory;
    }

    public String getQuantityDescription() {
        return quantityDescription;
    }

    public String getNutritionGrade() {
        return nutritionGrade;
    }

    public BigDecimal getUnitPrice() {
        return unitPrice;
    }

    public Integer getInventoryQuantity() {
        return inventoryQuantity;
    }

    public ProductStatus getStatus() {
        return status;
    }

    public String getSourceSystem() {
        return sourceSystem;
    }

    public Instant getSourceUpdatedAt() {
        return sourceUpdatedAt;
    }

    public Instant getSynchronizedAt() {
        return synchronizedAt;
    }

    public Long getVersion() {
        return version;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
