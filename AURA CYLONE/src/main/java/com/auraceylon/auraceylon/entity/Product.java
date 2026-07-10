package com.auraceylon.auraceylon.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "products")
public class Product {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(columnDefinition = "TEXT")
    private String description;

    private String category;

    @Column(name = "price_per_kg", nullable = false)
    private BigDecimal pricePerKg;

    @Column(name = "stock_kg")
    private BigDecimal stockKg = BigDecimal.ZERO;

    @Column(name = "image_url")
    private String imageUrl;

    @Column(name = "is_active")
    private Boolean isActive = true;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() { createdAt = LocalDateTime.now(); }

    // ── Getters & Setters ──
    public Long getId()                        { return id; }
    public void setId(Long id)                 { this.id = id; }

    public String getName()                    { return name; }
    public void setName(String name)           { this.name = name; }

    public String getDescription()             { return description; }
    public void setDescription(String d)       { this.description = d; }

    public String getCategory()                { return category; }
    public void setCategory(String c)          { this.category = c; }

    public BigDecimal getPricePerKg()          { return pricePerKg; }
    public void setPricePerKg(BigDecimal p)    { this.pricePerKg = p; }

    public BigDecimal getStockKg()             { return stockKg; }
    public void setStockKg(BigDecimal s)       { this.stockKg = s; }

    public String getImageUrl()                { return imageUrl; }
    public void setImageUrl(String u)          { this.imageUrl = u; }

    public Boolean getIsActive()               { return isActive; }
    public void setIsActive(Boolean a)         { this.isActive = a; }

    public LocalDateTime getCreatedAt()        { return createdAt; }
    public void setCreatedAt(LocalDateTime t)  { this.createdAt = t; }
}