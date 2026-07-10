package com.auraceylon.auraceylon.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Bulk order request submitted by a BULK_BUYER.
 * Goes through admin review: PENDING → APPROVED / REJECTED / FULFILLED.
 */
@Entity
@Table(name = "bulk_orders")
public class BulkOrder {

    public enum Status { PENDING, REVIEWING, APPROVED, REJECTED, FULFILLED, CANCELLED }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Who submitted the request
    @ManyToOne
    @JoinColumn(name = "buyer_id", nullable = false)
    private User buyer;

    // Which spice the buyer is interested in
    @Column(name = "product_interest", nullable = false)
    private String productInterest;

    // Desired quantity (whole kilograms for bulk)
    @Column(name = "quantity_required", nullable = false)
    private Integer quantityRequired;

    // Price the buyer is willing to pay per kg (negotiable)
    @Column(name = "target_price_per_kg", nullable = false)
    private BigDecimal targetPricePerKg;

    // Optional region preference (e.g. "Matale", "Galle")
    private String preferredRegion;

    // Free-form notes from the buyer (quality needs, delivery timeline, etc.)
    @Column(columnDefinition = "TEXT")
    private String notes;

    // Contact info captured at submission time
    @Column(name = "company_name")
    private String companyName;

    @Column(name = "contact_phone")
    private String contactPhone;

    @Column(name = "delivery_address", columnDefinition = "TEXT")
    private String deliveryAddress;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private Status status = Status.PENDING;

    // Admin's response / quote / reason for rejection
    @Column(name = "admin_response", columnDefinition = "TEXT")
    private String adminResponse;

    // Price admin has offered back — null until admin responds
    @Column(name = "quoted_price_per_kg")
    private BigDecimal quotedPricePerKg;

    @Column(name = "reviewed_at")
    private LocalDateTime reviewedAt;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = createdAt;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    // ── Derived: total estimated value at target price ──
    public BigDecimal getEstimatedTotal() {
        if (quantityRequired == null || targetPricePerKg == null) return BigDecimal.ZERO;
        return targetPricePerKg.multiply(new BigDecimal(quantityRequired));
    }

    // ── Getters & Setters ──
    public Long getId()                             { return id; }
    public void setId(Long id)                      { this.id = id; }

    public User getBuyer()                          { return buyer; }
    public void setBuyer(User buyer)                { this.buyer = buyer; }

    public String getProductInterest()              { return productInterest; }
    public void setProductInterest(String p)        { this.productInterest = p; }

    public Integer getQuantityRequired()            { return quantityRequired; }
    public void setQuantityRequired(Integer q)      { this.quantityRequired = q; }

    public BigDecimal getTargetPricePerKg()         { return targetPricePerKg; }
    public void setTargetPricePerKg(BigDecimal p)   { this.targetPricePerKg = p; }

    public String getPreferredRegion()              { return preferredRegion; }
    public void setPreferredRegion(String r)        { this.preferredRegion = r; }

    public String getNotes()                        { return notes; }
    public void setNotes(String n)                  { this.notes = n; }

    public String getCompanyName()                  { return companyName; }
    public void setCompanyName(String c)            { this.companyName = c; }

    public String getContactPhone()                 { return contactPhone; }
    public void setContactPhone(String c)           { this.contactPhone = c; }

    public String getDeliveryAddress()              { return deliveryAddress; }
    public void setDeliveryAddress(String d)        { this.deliveryAddress = d; }

    public Status getStatus()                       { return status; }
    public void setStatus(Status s)                 { this.status = s; }

    public String getAdminResponse()                { return adminResponse; }
    public void setAdminResponse(String r)          { this.adminResponse = r; }

    public BigDecimal getQuotedPricePerKg()         { return quotedPricePerKg; }
    public void setQuotedPricePerKg(BigDecimal q)   { this.quotedPricePerKg = q; }

    public LocalDateTime getReviewedAt()            { return reviewedAt; }
    public void setReviewedAt(LocalDateTime t)      { this.reviewedAt = t; }

    public LocalDateTime getCreatedAt()             { return createdAt; }
    public void setCreatedAt(LocalDateTime t)       { this.createdAt = t; }

    public LocalDateTime getUpdatedAt()             { return updatedAt; }
    public void setUpdatedAt(LocalDateTime t)       { this.updatedAt = t; }
}
