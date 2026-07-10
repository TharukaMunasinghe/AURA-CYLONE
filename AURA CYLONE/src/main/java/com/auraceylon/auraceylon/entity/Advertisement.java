package com.auraceylon.auraceylon.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "advertisements")
public class Advertisement {

    // ── Status tracks the lifecycle of an advertisement ──
    public enum Status { PENDING, APPROVED, REJECTED, EXPIRED, SUSPENDED }

    // ── Duration options in days ──
    public enum Duration {
        DAYS_7(7, new BigDecimal("299.00")),
        DAYS_14(14, new BigDecimal("499.00")),
        DAYS_30(30, new BigDecimal("899.00"));

        private final int days;
        private final BigDecimal fee;

        Duration(int days, BigDecimal fee) {
            this.days = days;
            this.fee = fee;
        }

        public int getDays() { return days; }
        public BigDecimal getFee() { return fee; }
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // ── The user who submitted this ad (can be farmer, customer, or bulk buyer) ──
    @ManyToOne
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(nullable = false)
    private String title;

    @Column(columnDefinition = "TEXT")
    private String description;

    // ── Category helps admin review and customers filter ──
    @Column
    private String category;

    // ── Banner image uploaded by the user ──
    @Column(name = "banner_url")
    private String bannerUrl;

    // ── Duration selected by user ──
    @Enumerated(EnumType.STRING)
    @Column(name = "duration")
    private Duration duration;

    // ── Fee paid for this ad ──
    @Column(name = "fee_paid")
    private BigDecimal feePaid;

    // ── Payment transaction ID ──
    @Column(name = "transaction_id")
    private String transactionId;

    // ── Current approval status ──
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private Status status = Status.PENDING;

    // ── Admin notes for rejection reason ──
    @Column(name = "admin_notes")
    private String adminNotes;

    // ── Date ad goes live and expires ──
    @Column(name = "start_date")
    private LocalDate startDate;

    @Column(name = "end_date")
    private LocalDate endDate;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        // Hard safety: every NEW advertisement must enter the admin review queue.
        // Admin approval is done via an explicit endpoint that updates status + dates.
        status = Status.PENDING;
        startDate = null;
        endDate = null;
    }

    // ── Helper: check if ad is currently active ──
    @Transient
    public boolean isActive() {
        if (status != Status.APPROVED) return false;
        if (startDate == null || endDate == null) return false;
        LocalDate today = LocalDate.now();
        return !today.isBefore(startDate) && !today.isAfter(endDate);
    }

    // ── Getters & Setters ──
    public Long getId()                             { return id; }
    public void setId(Long id)                      { this.id = id; }

    public User getUser()                           { return user; }
    public void setUser(User u)                     { this.user = u; }

    public String getTitle()                        { return title; }
    public void setTitle(String t)                  { this.title = t; }

    public String getDescription()                  { return description; }
    public void setDescription(String d)            { this.description = d; }

    public String getCategory()                     { return category; }
    public void setCategory(String c)               { this.category = c; }

    public String getBannerUrl()                    { return bannerUrl; }
    public void setBannerUrl(String b) {
        if (b == null || b.isBlank()) {
            this.bannerUrl = null;
            return;
        }
        String s = b.trim();
        // Always store a root-relative URL so browsers never resolve against /shop
        this.bannerUrl = s.startsWith("/") ? s : "/" + s;
    }

    /**
     * Path for {@code th:src} — real banner when set, otherwise a stock catalogue image.
     */
    @Transient
    public String getBannerImageWebPath() {
        if (bannerUrl != null && !bannerUrl.isBlank()) {
            String s = bannerUrl.trim();
            return s.startsWith("/") ? s : "/" + s;
        }
        return "/images/spices/cinnamon.jpg";
    }

    /** True when the farmer supplied a banner (not the stock fallback). */
    @Transient
    public boolean isBannerPresent() {
        return bannerUrl != null && !bannerUrl.isBlank();
    }

    public Duration getDuration()                   { return duration; }
    public void setDuration(Duration d)             { this.duration = d; }

    public BigDecimal getFeePaid()                  { return feePaid; }
    public void setFeePaid(BigDecimal f)            { this.feePaid = f; }

    public String getTransactionId()                { return transactionId; }
    public void setTransactionId(String t)          { this.transactionId = t; }

    public Status getStatus()                       { return status; }
    public void setStatus(Status s)                 { this.status = s; }

    public String getAdminNotes()                   { return adminNotes; }
    public void setAdminNotes(String n)             { this.adminNotes = n; }

    public LocalDate getStartDate()                 { return startDate; }
    public void setStartDate(LocalDate d)           { this.startDate = d; }

    public LocalDate getEndDate()                   { return endDate; }
    public void setEndDate(LocalDate d)             { this.endDate = d; }

    public LocalDateTime getCreatedAt()             { return createdAt; }
    public void setCreatedAt(LocalDateTime t)       { this.createdAt = t; }
}