package com.auraceylon.auraceylon.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "product_submissions")
public class ProductSubmission {

    // ── Status enum: tracks where in the approval flow this submission is ──
    public enum Status { PENDING, APPROVED, REJECTED }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // ── The farmer who submitted this product ──
    @ManyToOne
    @JoinColumn(name = "farmer_id", nullable = false)
    private User farmer;

    @Column(nullable = false)
    private String spiceName;

    private String category;

    // ── TEXT type allows longer descriptions without truncation ──
    @Column(columnDefinition = "TEXT")
    private String description;

    private BigDecimal quantityKg;
    private BigDecimal pricePerKg;
    private LocalDate harvestDate;

    // ── Best-before / expiry date declared by the farmer at submission time ──
    // Shown on the batch trace page so customers know how long the spice stays fresh.
    // Must be after harvest date; validated in FarmerController.
    @Column(name = "expiry_date")
    private LocalDate expiryDate;

    private String region;

    // ── Product image uploaded by farmer during submission ──
    @Column(name = "product_image_url")
    private String productImageUrl;

    // ── Health/taste benefits specific to this farmer's product ──
    @Column(name = "unique_benefits", columnDefinition = "TEXT")
    private String uniqueBenefits;

    // ── NEW: Harvest document / lab certificate uploaded by farmer ──
    // This is the digital document upload replacing physical paperwork
    @Column(name = "harvest_doc_url")
    private String harvestDocUrl;

    // ── NEW: Name/label of the uploaded document e.g. "Harvest Certificate 2026" ──
    @Column(name = "harvest_doc_name")
    private String harvestDocName;

    // ── Auto-generated QR code path when submission is approved ──
    @Column(name = "qr_code_path")
    private String qrCodePath;

    // ── Unique trace code for this submission e.g. SUB-2026-001 ──
    @Column(name = "trace_code", unique = true)
    private String traceCode;

    // ── Current approval status ──
    @Enumerated(EnumType.STRING)
    private Status status = Status.PENDING;

    // ── Admin notes: used for rejection reason shown to farmer ──
    // Farmer sees this when their submission is rejected so they know what to fix
    @Column(name = "admin_notes")
    private String adminNotes;

    // ── NEW: Farmer can mark their own listing as out of stock ──
    // Without removing it — keeps the record but hides from shop
    @Column(name = "is_out_of_stock")
    private Boolean isOutOfStock = false;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() { createdAt = LocalDateTime.now(); }

    // ── Getters & Setters ──
    public Long getId()                              { return id; }
    public void setId(Long id)                       { this.id = id; }

    public User getFarmer()                          { return farmer; }
    public void setFarmer(User f)                    { this.farmer = f; }

    public String getSpiceName()                     { return spiceName; }
    public void setSpiceName(String n)               { this.spiceName = n; }

    public String getCategory()                      { return category; }
    public void setCategory(String c)                { this.category = c; }

    public String getDescription()                   { return description; }
    public void setDescription(String d)             { this.description = d; }

    public BigDecimal getQuantityKg()                { return quantityKg; }
    public void setQuantityKg(BigDecimal q)          { this.quantityKg = q; }

    public BigDecimal getPricePerKg()                { return pricePerKg; }
    public void setPricePerKg(BigDecimal p)          { this.pricePerKg = p; }

    public LocalDate getHarvestDate()                { return harvestDate; }
    public void setHarvestDate(LocalDate d)          { this.harvestDate = d; }

    public LocalDate getExpiryDate()                 { return expiryDate; }
    public void setExpiryDate(LocalDate d)           { this.expiryDate = d; }

    public String getRegion()                        { return region; }
    public void setRegion(String r)                  { this.region = r; }

    public String getProductImageUrl()               { return productImageUrl; }
    public void setProductImageUrl(String u)         { this.productImageUrl = u; }

    public String getUniqueBenefits()                { return uniqueBenefits; }
    public void setUniqueBenefits(String b)          { this.uniqueBenefits = b; }

    public String getHarvestDocUrl()                 { return harvestDocUrl; }
    public void setHarvestDocUrl(String u)           { this.harvestDocUrl = u; }

    public String getHarvestDocName()                { return harvestDocName; }
    public void setHarvestDocName(String n)          { this.harvestDocName = n; }

    public String getQrCodePath()                    { return qrCodePath; }
    public void setQrCodePath(String q)              { this.qrCodePath = q; }

    public String getTraceCode()                     { return traceCode; }
    public void setTraceCode(String t)               { this.traceCode = t; }

    public Status getStatus()                        { return status; }
    public void setStatus(Status s)                  { this.status = s; }

    public String getAdminNotes()                    { return adminNotes; }
    public void setAdminNotes(String n)              { this.adminNotes = n; }

    public Boolean getIsOutOfStock()                 { return isOutOfStock; }
    public void setIsOutOfStock(Boolean o)           { this.isOutOfStock = o; }

    public LocalDateTime getCreatedAt()              { return createdAt; }
    public void setCreatedAt(LocalDateTime t)        { this.createdAt = t; }
}