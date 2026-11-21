package com.bulkbasket.negotiation.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "negotiation_round_audits")
public class NegotiationRoundAudit {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long windowId;

    @Column(nullable = false)
    private Integer attemptNumber; // 1, 2, 3 or 99 for Admin Finalize

    @Column(nullable = false)
    private Double counterOfferAmount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private RoundAction vendorAction = RoundAction.PENDING;

    private LocalDateTime actionTime;

    @Column(length = 500)
    private String notes;

    @Column(nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    public NegotiationRoundAudit() {}

    public NegotiationRoundAudit(Long windowId, Integer attemptNumber, Double counterOfferAmount,
                                 RoundAction vendorAction, String notes) {
        this.windowId = windowId;
        this.attemptNumber = attemptNumber;
        this.counterOfferAmount = counterOfferAmount;
        this.vendorAction = vendorAction;
        this.notes = notes;
        this.createdAt = LocalDateTime.now();
        if (vendorAction != RoundAction.PENDING) {
            this.actionTime = LocalDateTime.now();
        }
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

    public Integer getAttemptNumber() {
        return attemptNumber;
    }

    public void setAttemptNumber(Integer attemptNumber) {
        this.attemptNumber = attemptNumber;
    }

    public Double getCounterOfferAmount() {
        return counterOfferAmount;
    }

    public void setCounterOfferAmount(Double counterOfferAmount) {
        this.counterOfferAmount = counterOfferAmount;
    }

    public RoundAction getVendorAction() {
        return vendorAction;
    }

    public void setVendorAction(RoundAction vendorAction) {
        this.vendorAction = vendorAction;
        this.actionTime = LocalDateTime.now();
    }

    public LocalDateTime getActionTime() {
        return actionTime;
    }

    public void setActionTime(LocalDateTime actionTime) {
        this.actionTime = actionTime;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
