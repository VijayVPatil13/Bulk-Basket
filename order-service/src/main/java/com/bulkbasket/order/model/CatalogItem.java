package com.bulkbasket.order.model;

import jakarta.persistence.*;

@Entity
@Table(name = "catalog_items")
public class CatalogItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private String category;

    @Column(nullable = false)
    private String unit;

    @Column(nullable = false)
    private Double baseUnitPrice;

    private String imageUrl;

    @Column(length = 1000)
    private String description;

    public CatalogItem() {}

    public CatalogItem(String name, String category, String unit, Double baseUnitPrice, String imageUrl, String description) {
        this.name = name;
        this.category = category;
        this.unit = unit;
        this.baseUnitPrice = baseUnitPrice;
        this.imageUrl = imageUrl;
        this.description = description;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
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

    public Double getBaseUnitPrice() {
        return baseUnitPrice;
    }

    public void setBaseUnitPrice(Double baseUnitPrice) {
        this.baseUnitPrice = baseUnitPrice;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }
}
