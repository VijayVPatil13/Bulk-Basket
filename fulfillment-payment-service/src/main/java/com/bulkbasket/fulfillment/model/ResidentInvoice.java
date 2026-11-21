package com.bulkbasket.fulfillment.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "resident_invoices", uniqueConstraints = {
        @UniqueConstraint(columnNames = {"windowId", "residentId"})
})
public class ResidentInvoice {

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
    private Double baseTotal;

    @Column(nullable = false)
    private Double proratedFinalShare;

    private Double priceRatio;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private InvoiceStatus status = InvoiceStatus.UNPAID;

    private LocalDateTime paidAt;

    private String paymentReference;

    @Column(nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    public ResidentInvoice() {}

    public ResidentInvoice(Long windowId, Long residentId, String residentEmail, String residentName,
                           Double baseTotal, Double proratedFinalShare, Double priceRatio) {
        this.windowId = windowId;
        this.residentId = residentId;
        this.residentEmail = residentEmail;
        this.residentName = residentName;
        this.baseTotal = baseTotal;
        this.proratedFinalShare = proratedFinalShare;
        this.priceRatio = priceRatio;
        this.status = InvoiceStatus.UNPAID;
        this.createdAt = LocalDateTime.now();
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

    public Double getBaseTotal() {
        return baseTotal;
    }

    public void setBaseTotal(Double baseTotal) {
        this.baseTotal = baseTotal;
    }

    public Double getProratedFinalShare() {
        return proratedFinalShare;
    }

    public void setProratedFinalShare(Double proratedFinalShare) {
        this.proratedFinalShare = proratedFinalShare;
    }

    public Double getPriceRatio() {
        return priceRatio;
    }

    public void setPriceRatio(Double priceRatio) {
        this.priceRatio = priceRatio;
    }

    public InvoiceStatus getStatus() {
        return status;
    }

    public void setStatus(InvoiceStatus status) {
        this.status = status;
    }

    public LocalDateTime getPaidAt() {
        return paidAt;
    }

    public void setPaidAt(LocalDateTime paidAt) {
        this.paidAt = paidAt;
    }

    public String getPaymentReference() {
        return paymentReference;
    }

    public void setPaymentReference(String paymentReference) {
        this.paymentReference = paymentReference;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
