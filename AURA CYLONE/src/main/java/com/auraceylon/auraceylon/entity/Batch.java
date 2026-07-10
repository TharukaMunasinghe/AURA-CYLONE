package com.auraceylon.auraceylon.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "batches")
public class Batch {

    /**
     * Lifecycle state as required by the master spec. Most transitions are
     * derived automatically from remaining sachet stock by
     * {@link com.auraceylon.auraceylon.service.BatchService#refreshStatus};
     * {@code ARCHIVED} is only ever set explicitly by an admin action and is
     * treated as terminal (the batch is hidden from the shop).
     */
    public enum Status { AVAILABLE, LOW_STOCK, OUT_OF_STOCK, ARCHIVED }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "batch_code", unique = true, nullable = false)
    private String batchCode;

    @ManyToOne
    @JoinColumn(name = "submission_id", nullable = false)
    private ProductSubmission submission;

    @Column(name = "quantity_kg")
    private BigDecimal quantityKg;

    // ── Costs ──
    @Column(name = "processing_cost")
    private BigDecimal processingCost;

    @Column(name = "packaging_cost")
    private BigDecimal packagingCost;

    @Column(name = "selling_price_per_kg")
    private BigDecimal sellingPricePerKg;

    @Column(name = "total_cost")
    private BigDecimal totalCost;

    @Column(name = "commission_amount")
    private BigDecimal commissionAmount;

    @Column(name = "profit")
    private BigDecimal profit;

    // ── Sachet breakdown (auto-calculated from quantityKg) ──
    // Formula: 1 kg = 10 × 100g sachets, 4 × 250g, 2 × 500g
    // Admin decides the split (e.g. 50% to 100g, 30% to 250g, 20% to 500g)

    @Column(name = "sachets_100g")
    private Integer sachets100g;   // number of 100g packs

    @Column(name = "sachets_250g")
    private Integer sachets250g;   // number of 250g packs

    @Column(name = "sachets_500g")
    private Integer sachets500g;   // number of 500g packs

    // Retail prices per sachet
    @Column(name = "price_100g")
    private BigDecimal price100g;

    @Column(name = "price_250g")
    private BigDecimal price250g;

    @Column(name = "price_500g")
    private BigDecimal price500g;

    // Remaining stock in sachets (decremented as orders come in)
    @Column(name = "stock_100g")
    private Integer stock100g;

    @Column(name = "stock_250g")
    private Integer stock250g;

    @Column(name = "stock_500g")
    private Integer stock500g;

    // ── QR & Traceability ──
    @Column(name = "qr_code_path")
    private String qrCodePath;

    @Column(name = "lab_results")
    private String labResults;

    @Column(name = "notes", columnDefinition = "TEXT")
    private String notes;

    @Column(name = "is_published")
    private Boolean isPublished = false; // true = visible in shop

    /**
     * Lifecycle status. Kept in sync with sachet stock by BatchService so
     * admin dashboards and the public trace page can render a consistent
     * badge without each caller having to re-compute availability.
     */
    @Enumerated(EnumType.STRING)
    @Column(name = "status", length = 20)
    private Status status = Status.AVAILABLE;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() { createdAt = LocalDateTime.now(); }

    // ── Getters & Setters ──
    public Long getId()                              { return id; }
    public void setId(Long id)                       { this.id = id; }

    public String getBatchCode()                     { return batchCode; }
    public void setBatchCode(String c)               { this.batchCode = c; }

    public ProductSubmission getSubmission()          { return submission; }
    public void setSubmission(ProductSubmission s)    { this.submission = s; }

    public BigDecimal getQuantityKg()                { return quantityKg; }
    public void setQuantityKg(BigDecimal q)          { this.quantityKg = q; }

    public BigDecimal getProcessingCost()            { return processingCost; }
    public void setProcessingCost(BigDecimal c)      { this.processingCost = c; }

    public BigDecimal getPackagingCost()             { return packagingCost; }
    public void setPackagingCost(BigDecimal c)       { this.packagingCost = c; }

    public BigDecimal getSellingPricePerKg()         { return sellingPricePerKg; }
    public void setSellingPricePerKg(BigDecimal p)   { this.sellingPricePerKg = p; }

    public BigDecimal getTotalCost()                 { return totalCost; }
    public void setTotalCost(BigDecimal t)           { this.totalCost = t; }

    public BigDecimal getCommissionAmount()          { return commissionAmount; }
    public void setCommissionAmount(BigDecimal c)    { this.commissionAmount = c; }

    public BigDecimal getProfit()                    { return profit; }
    public void setProfit(BigDecimal p)              { this.profit = p; }

    public Integer getSachets100g()                  { return sachets100g; }
    public void setSachets100g(Integer s)            { this.sachets100g = s; }

    public Integer getSachets250g()                  { return sachets250g; }
    public void setSachets250g(Integer s)            { this.sachets250g = s; }

    public Integer getSachets500g()                  { return sachets500g; }
    public void setSachets500g(Integer s)            { this.sachets500g = s; }

    public BigDecimal getPrice100g()                 { return price100g; }
    public void setPrice100g(BigDecimal p)           { this.price100g = p; }

    public BigDecimal getPrice250g()                 { return price250g; }
    public void setPrice250g(BigDecimal p)           { this.price250g = p; }

    public BigDecimal getPrice500g()                 { return price500g; }
    public void setPrice500g(BigDecimal p)           { this.price500g = p; }

    public Integer getStock100g()                    { return stock100g; }
    public void setStock100g(Integer s)              { this.stock100g = s; }

    public Integer getStock250g()                    { return stock250g; }
    public void setStock250g(Integer s)              { this.stock250g = s; }

    public Integer getStock500g()                    { return stock500g; }
    public void setStock500g(Integer s)              { this.stock500g = s; }

    public String getQrCodePath()                    { return qrCodePath; }
    public void setQrCodePath(String q)              { this.qrCodePath = q; }

    public String getLabResults()                    { return labResults; }
    public void setLabResults(String l)              { this.labResults = l; }

    public String getNotes()                         { return notes; }
    public void setNotes(String n)                   { this.notes = n; }

    public Boolean getIsPublished()                  { return isPublished; }
    public void setIsPublished(Boolean p)            { this.isPublished = p; }

    public Status getStatus()                        { return status; }
    public void setStatus(Status s)                  { this.status = s; }

    public LocalDateTime getCreatedAt()              { return createdAt; }
    public void setCreatedAt(LocalDateTime t)        { this.createdAt = t; }
}