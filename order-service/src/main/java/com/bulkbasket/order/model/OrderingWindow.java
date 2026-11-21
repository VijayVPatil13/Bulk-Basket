package com.bulkbasket.order.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "ordering_windows")
public class OrderingWindow {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String title;

    @Column(nullable = false)
    private LocalDateTime startTime;

    @Column(nullable = false)
    private LocalDateTime endTime;

    @Column(nullable = false)
    private Double maxMarginPercent = 20.0;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private WindowStatus status = WindowStatus.WINDOW_OPEN;

    private Double baselineGrandTotal;

    private Double finalPrice;

    @Column(nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    private LocalDateTime updatedAt = LocalDateTime.now();

    public OrderingWindow() {}

    public OrderingWindow(String title, LocalDateTime startTime, LocalDateTime endTime, Double maxMarginPercent) {
        this.title = title;
        this.startTime = startTime;
        this.endTime = endTime;
        this.maxMarginPercent = maxMarginPercent != null ? maxMarginPercent : 20.0;
        this.status = WindowStatus.WINDOW_OPEN;
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public LocalDateTime getStartTime() {
        return startTime;
    }

    public void setStartTime(LocalDateTime startTime) {
        this.startTime = startTime;
    }

    public LocalDateTime getEndTime() {
        return endTime;
    }

    public void setEndTime(LocalDateTime endTime) {
        this.endTime = endTime;
    }

    public Double getMaxMarginPercent() {
        return maxMarginPercent;
    }

    public void setMaxMarginPercent(Double maxMarginPercent) {
        this.maxMarginPercent = maxMarginPercent;
    }

    public WindowStatus getStatus() {
        return status;
    }

    public void setStatus(WindowStatus status) {
        this.status = status;
        this.updatedAt = LocalDateTime.now();
    }

    public Double getBaselineGrandTotal() {
        return baselineGrandTotal;
    }

    public void setBaselineGrandTotal(Double baselineGrandTotal) {
        this.baselineGrandTotal = baselineGrandTotal;
    }

    public Double getFinalPrice() {
        return finalPrice;
    }

    public void setFinalPrice(Double finalPrice) {
        this.finalPrice = finalPrice;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
