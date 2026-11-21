package com.bulkbasket.order.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "basket_items", uniqueConstraints = {
        @UniqueConstraint(columnNames = {"windowId", "residentId", "catalogItemId"})
})
public class BasketItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long windowId;

    @Column(nullable = false)
    private Long residentId;

    @Column(nullable = false)
    private String residentEmail;

    private String residentName;

    @Column(nullable = false)
    private Long catalogItemId;

    @Column(nullable = false)
    private String catalogItemName;

    private String category;

    @Column(nullable = false)
    private String unit;

    @Column(nullable = false)
    private Double unitPrice;

    @Column(nullable = false)
    private Integer quantity;

    @Column(nullable = false)
    private Double totalBasePrice;

    private LocalDateTime updatedAt = LocalDateTime.now();

    public BasketItem() {}

    public BasketItem(Long windowId, Long residentId, String residentEmail, String residentName,
                      Long catalogItemId, String catalogItemName, String category, String unit,
                      Double unitPrice, Integer quantity) {
        this.windowId = windowId;
        this.residentId = residentId;
        this.residentEmail = residentEmail;
        this.residentName = residentName;
        this.catalogItemId = catalogItemId;
        this.catalogItemName = catalogItemName;
        this.category = category;
        this.unit = unit;
        this.unitPrice = unitPrice;
        this.quantity = quantity;
        this.totalBasePrice = Math.round(unitPrice * quantity * 100.0) / 100.0;
        this.updatedAt = LocalDateTime.now();
    }

    public void updateQuantity(int newQuantity) {
        this.quantity = newQuantity;
        this.totalBasePrice = Math.round(this.unitPrice * newQuantity * 100.0) / 100.0;
        this.updatedAt = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getWindowId() {
        return windowId;
    }

    public void setWindowId(Long windowId) {
        this.windowId = windowId;
    }

    public Long getResidentId() {
        return residentId;
    }

    public void setResidentId(Long residentId) {
        this.residentId = residentId;
    }

    public String getResidentEmail() {
        return residentEmail;
    }

    public void setResidentEmail(String residentEmail) {
        this.residentEmail = residentEmail;
    }

    public String getResidentName() {
        return residentName;
    }

    public void setResidentName(String residentName) {
        this.residentName = residentName;
    }

    public Long getCatalogItemId() {
        return catalogItemId;
    }

    public void setCatalogItemId(Long catalogItemId) {
        this.catalogItemId = catalogItemId;
    }

    public String getCatalogItemName() {
        return catalogItemName;
    }

    public void setCatalogItemName(String catalogItemName) {
        this.catalogItemName = catalogItemName;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getUnit() {
        return unit;
    }

    public void setUnit(String unit) {
        this.unit = unit;
    }

    public Double getUnitPrice() {
        return unitPrice;
    }

    public void setUnitPrice(Double unitPrice) {
        this.unitPrice = unitPrice;
    }

    public Integer getQuantity() {
        return quantity;
    }

    public void setQuantity(Integer quantity) {
        this.quantity = quantity;
    }

    public Double getTotalBasePrice() {
        return totalBasePrice;
    }

    public void setTotalBasePrice(Double totalBasePrice) {
        this.totalBasePrice = totalBasePrice;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
