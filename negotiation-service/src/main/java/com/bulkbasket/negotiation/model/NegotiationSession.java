package com.bulkbasket.negotiation.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "negotiation_sessions")
public class NegotiationSession {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private Long windowId;

    @Column(nullable = false)
    private Double baselineGrandTotal;

    @Column(nullable = false)
    private Double maxMarginPercent = 20.0;

    private Double vendorTargetStartPrice; // P_start: 0.70 * baselineGrandTotal (-30%)

    private Double maxAcceptablePrice;     // P_max: 0.90 * baselineGrandTotal (-10%)

    private Double vendorInitialPrice;

    @Column(nullable = false)
    private Integer currentAttempt = 0; // 0: no quote yet, 1..3: active counter-offer attempts

    private Double currentCounterOffer;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private NegotiationStatus status = NegotiationStatus.AGGREGATED_PENDING_VENDOR;

    private Double finalPrice;

    @Column(nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    private LocalDateTime updatedAt = LocalDateTime.now();

    public NegotiationSession() {}

    public NegotiationSession(Long windowId, Double baselineGrandTotal, Double maxMarginPercent) {
        this.windowId = windowId;
        this.baselineGrandTotal = baselineGrandTotal;
        this.maxMarginPercent = maxMarginPercent != null ? maxMarginPercent : 20.0;
        this.vendorTargetStartPrice = baselineGrandTotal != null ? Math.round(baselineGrandTotal * 0.70 * 100.0) / 100.0 : 0.0;
        this.maxAcceptablePrice = baselineGrandTotal != null ? Math.round(baselineGrandTotal * 0.90 * 100.0) / 100.0 : 0.0;
        this.status = NegotiationStatus.AGGREGATED_PENDING_VENDOR;
        this.currentAttempt = 0;
        this.createdAt = LocalDateTime.now();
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

    public Double getBaselineGrandTotal() {
        return baselineGrandTotal;
    }

    public void setBaselineGrandTotal(Double baselineGrandTotal) {
        this.baselineGrandTotal = baselineGrandTotal;
    }

    public Double getMaxMarginPercent() {
        return maxMarginPercent;
    }

    public void setMaxMarginPercent(Double maxMarginPercent) {
        this.maxMarginPercent = maxMarginPercent;
    }

    public Double getVendorTargetStartPrice() {
        if (vendorTargetStartPrice != null) return vendorTargetStartPrice;
        if (baselineGrandTotal != null) return Math.round(baselineGrandTotal * 0.70 * 100.0) / 100.0;
        return 0.0;
    }

    public void setVendorTargetStartPrice(Double vendorTargetStartPrice) {
        this.vendorTargetStartPrice = vendorTargetStartPrice;
    }

    public Double getMaxAcceptablePrice() {
        if (maxAcceptablePrice != null) return maxAcceptablePrice;
        if (baselineGrandTotal != null) return Math.round(baselineGrandTotal * 0.90 * 100.0) / 100.0;
        return 0.0;
    }

    public void setMaxAcceptablePrice(Double maxAcceptablePrice) {
        this.maxAcceptablePrice = maxAcceptablePrice;
    }

    public Double getVendorInitialPrice() {
        return vendorInitialPrice;
    }

    public void setVendorInitialPrice(Double vendorInitialPrice) {
        this.vendorInitialPrice = vendorInitialPrice;
    }

    public Integer getCurrentAttempt() {
        return currentAttempt;
    }

    public void setCurrentAttempt(Integer currentAttempt) {
        this.currentAttempt = currentAttempt;
    }

    public Double getCurrentCounterOffer() {
        return currentCounterOffer;
    }

    public void setCurrentCounterOffer(Double currentCounterOffer) {
        this.currentCounterOffer = currentCounterOffer;
    }

    public NegotiationStatus getStatus() {
        return status;
    }

    public void setStatus(NegotiationStatus status) {
        this.status = status;
        this.updatedAt = LocalDateTime.now();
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
