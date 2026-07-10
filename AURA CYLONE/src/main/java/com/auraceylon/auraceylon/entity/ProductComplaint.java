package com.auraceylon.auraceylon.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * Customer-raised quality complaint about a purchased product.
 * Not a logistics ticket — this is for post-delivery product quality /
 * authenticity / damage concerns that the admin team triages.
 */
@Entity
@Table(name = "product_complaints")
public class ProductComplaint {

    public enum Status  { PENDING, IN_REVIEW, RESOLVED, REJECTED }
    public enum Type    {
        DAMAGED, WRONG_PRODUCT, POOR_QUALITY, BAD_SMELL,
        CONTAMINATION, STALE_EXPIRED, PACKAGING, OTHER
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // ── Who raised it ──
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "customer_id", nullable = false)
    private User customer;

    // ── What it's about (all optional after order ref) ──
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_id")
    private Order relatedOrder;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "batch_id")
    private Batch batch;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "submission_id")
    private ProductSubmission submission;

    @Column(name = "product_name_snapshot")
    private String productNameSnapshot;

    @Column(name = "batch_code_snapshot")
    private String batchCodeSnapshot;

    @Enumerated(EnumType.STRING)
    @Column(name = "complaint_type", nullable = false)
    private Type complaintType;

    @Column(name = "description", columnDefinition = "TEXT", nullable = false)
    private String description;

    @Column(name = "image_path")
    private String imagePath;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private Status status = Status.PENDING;

    @Column(name = "admin_response", columnDefinition = "TEXT")
    private String adminResponse;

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
    protected void onUpdate() { updatedAt = LocalDateTime.now(); }

    // ── Getters / Setters ──
    public Long getId()                              { return id; }
    public void setId(Long id)                       { this.id = id; }

    public User getCustomer()                        { return customer; }
    public void setCustomer(User c)                  { this.customer = c; }

    public Order getRelatedOrder()                   { return relatedOrder; }
    public void setRelatedOrder(Order o)             { this.relatedOrder = o; }

    public Batch getBatch()                          { return batch; }
    public void setBatch(Batch b)                    { this.batch = b; }

    public ProductSubmission getSubmission()         { return submission; }
    public void setSubmission(ProductSubmission s)   { this.submission = s; }

    public String getProductNameSnapshot()           { return productNameSnapshot; }
    public void setProductNameSnapshot(String n)     { this.productNameSnapshot = n; }

    public String getBatchCodeSnapshot()             { return batchCodeSnapshot; }
    public void setBatchCodeSnapshot(String b)       { this.batchCodeSnapshot = b; }

    public Type getComplaintType()                   { return complaintType; }
    public void setComplaintType(Type t)             { this.complaintType = t; }

    public String getDescription()                   { return description; }
    public void setDescription(String d)             { this.description = d; }

    public String getImagePath()                     { return imagePath; }
    public void setImagePath(String p)               { this.imagePath = p; }

    public Status getStatus()                        { return status; }
    public void setStatus(Status s)                  { this.status = s; }

    public String getAdminResponse()                 { return adminResponse; }
    public void setAdminResponse(String r)           { this.adminResponse = r; }

    public LocalDateTime getCreatedAt()              { return createdAt; }
    public void setCreatedAt(LocalDateTime t)        { this.createdAt = t; }

    public LocalDateTime getUpdatedAt()              { return updatedAt; }
    public void setUpdatedAt(LocalDateTime t)        { this.updatedAt = t; }

    // ── Display helpers ──
    public String getTypeLabel() {
        if (complaintType == null) return "—";
        return switch (complaintType) {
            case DAMAGED         -> "Damaged product";
            case WRONG_PRODUCT   -> "Wrong product";
            case POOR_QUALITY    -> "Poor quality";
            case BAD_SMELL       -> "Bad smell";
            case CONTAMINATION   -> "Contamination concern";
            case STALE_EXPIRED   -> "Stale / expired";
            case PACKAGING       -> "Packaging issue";
            case OTHER           -> "Other";
        };
    }

    public String getDisplayBatchCode() {
        if (batchCodeSnapshot != null && !batchCodeSnapshot.isBlank()) {
            return batchCodeSnapshot;
        }
        if (batch != null && batch.getBatchCode() != null && !batch.getBatchCode().isBlank()) {
            return batch.getBatchCode();
        }
        // Legacy fallback: infer from linked order items when this complaint was
        // created without a direct batch reference.
        if (relatedOrder != null && relatedOrder.getItems() != null) {
            String wanted = productNameSnapshot != null ? productNameSnapshot.trim() : null;
            for (OrderItem item : relatedOrder.getItems()) {
                if (item == null || item.getBatch() == null) continue;
                String candidate = item.getBatch().getBatchCode();
                if (candidate == null || candidate.isBlank()) continue;
                if (wanted == null || wanted.isBlank()) return candidate;
                String spice = item.getBatch().getSubmission() != null
                        ? item.getBatch().getSubmission().getSpiceName()
                        : null;
                if (spice != null && spice.equalsIgnoreCase(wanted)) return candidate;
            }
        }
        return null;
    }
}
