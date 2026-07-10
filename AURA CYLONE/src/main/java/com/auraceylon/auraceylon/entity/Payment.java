package com.auraceylon.auraceylon.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "payments")
public class Payment {

    public enum Type { ORDER, MEMBERSHIP, ADVERTISEMENT, BULK_ORDER }
    public enum Status { SUCCESS, FAILED, PENDING }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "amount", nullable = false)
    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false)
    private Type type;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private Status status = Status.PENDING;

    @Column(name = "transaction_id", unique = true)
    private String transactionId;

    // Reference to the order if this payment is for an order
    @Column(name = "order_id")
    private Long orderId;

    // Card details (masked for display)
    @Column(name = "card_last_four")
    private String cardLastFour;

    @Column(name = "cardholder_name")
    private String cardholderName;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() { createdAt = LocalDateTime.now(); }

    // ── Getters & Setters ──
    public Long getId()                             { return id; }
    public void setId(Long id)                      { this.id = id; }

    public User getUser()                           { return user; }
    public void setUser(User user)                  { this.user = user; }

    public BigDecimal getAmount()                   { return amount; }
    public void setAmount(BigDecimal a)             { this.amount = a; }

    public Type getType()                           { return type; }
    public void setType(Type type)                  { this.type = type; }

    public Status getStatus()                       { return status; }
    public void setStatus(Status s)                 { this.status = s; }

    public String getTransactionId()                { return transactionId; }
    public void setTransactionId(String t)          { this.transactionId = t; }

    public Long getOrderId()                        { return orderId; }
    public void setOrderId(Long o)                  { this.orderId = o; }

    public String getCardLastFour()                 { return cardLastFour; }
    public void setCardLastFour(String c)           { this.cardLastFour = c; }

    public String getCardholderName()               { return cardholderName; }
    public void setCardholderName(String c)         { this.cardholderName = c; }

    public LocalDateTime getCreatedAt()             { return createdAt; }
    public void setCreatedAt(LocalDateTime t)       { this.createdAt = t; }
}