package com.auraceylon.auraceylon.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "memberships")
public class Membership {

    public enum Plan { MONTHLY, ANNUAL }
    public enum Status { ACTIVE, EXPIRED, CANCELLED }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Enumerated(EnumType.STRING)
    private Plan plan;

    @Enumerated(EnumType.STRING)
    private Status status = Status.ACTIVE;

    @Column(name = "amount_paid")
    private BigDecimal amountPaid;

    @Column(name = "transaction_id")
    private String transactionId;

    @Column(name = "started_at")
    private LocalDateTime startedAt;

    @Column(name = "expires_at")
    private LocalDateTime expiresAt;

    @PrePersist
    protected void onCreate() { startedAt = LocalDateTime.now(); }

    // ── Getters & Setters ──
    public Long getId()                         { return id; }
    public void setId(Long id)                  { this.id = id; }

    public User getUser()                       { return user; }
    public void setUser(User user)              { this.user = user; }

    public Plan getPlan()                       { return plan; }
    public void setPlan(Plan plan)              { this.plan = plan; }

    public Status getStatus()                   { return status; }
    public void setStatus(Status s)             { this.status = s; }

    public BigDecimal getAmountPaid()           { return amountPaid; }
    public void setAmountPaid(BigDecimal a)     { this.amountPaid = a; }

    public String getTransactionId()            { return transactionId; }
    public void setTransactionId(String t)      { this.transactionId = t; }

    public LocalDateTime getStartedAt()         { return startedAt; }
    public void setStartedAt(LocalDateTime t)   { this.startedAt = t; }

    public LocalDateTime getExpiresAt()         { return expiresAt; }
    public void setExpiresAt(LocalDateTime t)   { this.expiresAt = t; }
}