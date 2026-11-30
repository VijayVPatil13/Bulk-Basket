package com.bulkbasket.negotiation.event;

import java.time.LocalDateTime;

public class PriceLockedEvent {
    private Long windowId;
    private Double finalPrice;
    private Double baselineTotal;
    private LocalDateTime lockedAt;

    public PriceLockedEvent() {
    }

    public PriceLockedEvent(Long windowId, Double finalPrice, Double baselineTotal, LocalDateTime lockedAt) {
        this.windowId = windowId;
        this.finalPrice = finalPrice;
        this.baselineTotal = baselineTotal;
        this.lockedAt = lockedAt != null ? lockedAt : LocalDateTime.now();
    }

    public Long getWindowId() {
        return windowId;
    }

    public void setWindowId(Long windowId) {
        this.windowId = windowId;
    }

    public Double getFinalPrice() {
        return finalPrice;
    }

    public void setFinalPrice(Double finalPrice) {
        this.finalPrice = finalPrice;
    }

    public Double getBaselineTotal() {
        return baselineTotal;
    }

    public void setBaselineTotal(Double baselineTotal) {
        this.baselineTotal = baselineTotal;
    }

    public LocalDateTime getLockedAt() {
        return lockedAt;
    }

    public void setLockedAt(LocalDateTime lockedAt) {
        this.lockedAt = lockedAt;
    }
}
