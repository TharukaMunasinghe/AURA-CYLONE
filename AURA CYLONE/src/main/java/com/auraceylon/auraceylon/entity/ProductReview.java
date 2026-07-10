package com.auraceylon.auraceylon.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * Customer product review. One review per (customer, spice-level submission)
 * keeps the UX clean — the canonical spice page aggregates reviews across
 * all farmer submissions of the same spice.
 */
@Entity
@Table(name = "product_reviews")
public class ProductReview {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "customer_id", nullable = false)
    private User customer;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "submission_id", nullable = false)
    private ProductSubmission submission;

    /** 1..5 overall rating */
    @Column(name = "rating", nullable = false)
    private Integer rating;

    @Column(name = "comment", columnDefinition = "TEXT")
    private String comment;

    /** Optional focused dimensions, each 1..5, nullable. */
    @Column(name = "freshness_rating")
    private Integer freshnessRating;

    @Column(name = "aroma_rating")
    private Integer aromaRating;

    @Column(name = "packaging_rating")
    private Integer packagingRating;

    @Column(name = "authenticity_rating")
    private Integer authenticityRating;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() { createdAt = LocalDateTime.now(); }

    // ── Getters / Setters ──
    public Long getId()                          { return id; }
    public void setId(Long id)                   { this.id = id; }

    public User getCustomer()                    { return customer; }
    public void setCustomer(User c)              { this.customer = c; }

    public ProductSubmission getSubmission()     { return submission; }
    public void setSubmission(ProductSubmission s){ this.submission = s; }

    public Integer getRating()                   { return rating; }
    public void setRating(Integer r)             { this.rating = r; }

    public String getComment()                   { return comment; }
    public void setComment(String c)             { this.comment = c; }

    public Integer getFreshnessRating()          { return freshnessRating; }
    public void setFreshnessRating(Integer r)    { this.freshnessRating = r; }

    public Integer getAromaRating()              { return aromaRating; }
    public void setAromaRating(Integer r)        { this.aromaRating = r; }

    public Integer getPackagingRating()          { return packagingRating; }
    public void setPackagingRating(Integer r)    { this.packagingRating = r; }

    public Integer getAuthenticityRating()       { return authenticityRating; }
    public void setAuthenticityRating(Integer r) { this.authenticityRating = r; }

    public LocalDateTime getCreatedAt()          { return createdAt; }
    public void setCreatedAt(LocalDateTime t)    { this.createdAt = t; }
}
