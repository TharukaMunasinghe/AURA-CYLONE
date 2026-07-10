package com.auraceylon.auraceylon.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "orders")
public class Order {

    public enum Status { PENDING, CONFIRMED, PROCESSING, SHIPPED, DELIVERED, CANCELLED }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "customer_id", nullable = false)
    private User customer;

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, fetch = FetchType.EAGER)
    private List<OrderItem> items = new ArrayList<>();

    @Column(name = "total_amount", nullable = false)
    private BigDecimal totalAmount;

    @Column(name = "promo_code_used")
    private String promoCodeUsed;

    @Column(name = "discount_amount")
    private BigDecimal discountAmount;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private Status status = Status.PENDING;

    // Shipping details
    @Column(name = "shipping_name")
    private String shippingName;

    @Column(name = "shipping_address")
    private String shippingAddress;

    @Column(name = "shipping_city")
    private String shippingCity;

    @Column(name = "shipping_phone")
    private String shippingPhone;

    @Column(name = "transaction_id")
    private String transactionId;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() { createdAt = LocalDateTime.now(); }

    // ── Getters & Setters ──
    public Long getId()                             { return id; }
    public void setId(Long id)                      { this.id = id; }

    public User getCustomer()                       { return customer; }
    public void setCustomer(User customer)          { this.customer = customer; }

    public List<OrderItem> getItems()               { return items; }
    public void setItems(List<OrderItem> items)     { this.items = items; }

    public BigDecimal getTotalAmount()              { return totalAmount; }
    public void setTotalAmount(BigDecimal t)        { this.totalAmount = t; }

    public String getPromoCodeUsed()                { return promoCodeUsed; }
    public void setPromoCodeUsed(String c)          { this.promoCodeUsed = c; }

    public BigDecimal getDiscountAmount()           { return discountAmount; }
    public void setDiscountAmount(BigDecimal d)     { this.discountAmount = d; }

    public Status getStatus()                       { return status; }
    public void setStatus(Status status)            { this.status = status; }

    public String getShippingName()                 { return shippingName; }
    public void setShippingName(String s)           { this.shippingName = s; }

    public String getShippingAddress()              { return shippingAddress; }
    public void setShippingAddress(String s)        { this.shippingAddress = s; }

    public String getShippingCity()                 { return shippingCity; }
    public void setShippingCity(String s)           { this.shippingCity = s; }

    public String getShippingPhone()                { return shippingPhone; }
    public void setShippingPhone(String s)          { this.shippingPhone = s; }

    public String getTransactionId()                { return transactionId; }
    public void setTransactionId(String t)          { this.transactionId = t; }

    public LocalDateTime getCreatedAt()             { return createdAt; }
    public void setCreatedAt(LocalDateTime t)       { this.createdAt = t; }
}