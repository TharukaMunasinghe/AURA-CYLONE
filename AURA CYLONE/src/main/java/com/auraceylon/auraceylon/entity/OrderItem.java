package com.auraceylon.auraceylon.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "order_items")
public class OrderItem {

    // Size options matching your Batch sachet sizes
    public enum Size { SIZE_100G, SIZE_250G, SIZE_500G }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "order_id", nullable = false)
    private Order order;

    @ManyToOne
    @JoinColumn(name = "batch_id", nullable = false)
    private Batch batch;

    @Enumerated(EnumType.STRING)
    @Column(name = "size", nullable = false)
    private Size size;

    @Column(name = "quantity", nullable = false)
    private Integer quantity;

    // Price at time of purchase (snapshot — in case batch price changes later)
    @Column(name = "unit_price", nullable = false)
    private BigDecimal unitPrice;

    @Column(name = "subtotal", nullable = false)
    private BigDecimal subtotal;

    // ── Getters & Setters ──
    public Long getId()                         { return id; }
    public void setId(Long id)                  { this.id = id; }

    public Order getOrder()                     { return order; }
    public void setOrder(Order order)           { this.order = order; }

    public Batch getBatch()                     { return batch; }
    public void setBatch(Batch batch)           { this.batch = batch; }

    public Size getSize()                       { return size; }
    public void setSize(Size size)              { this.size = size; }

    public Integer getQuantity()                { return quantity; }
    public void setQuantity(Integer q)          { this.quantity = q; }

    public BigDecimal getUnitPrice()            { return unitPrice; }
    public void setUnitPrice(BigDecimal p)      { this.unitPrice = p; }

    public BigDecimal getSubtotal()             { return subtotal; }
    public void setSubtotal(BigDecimal s)       { this.subtotal = s; }

    // ── Helper: human-readable size label ──
    public String getSizeLabel() {
        if (size == null) return "";
        return switch (size) {
            case SIZE_100G -> "100g";
            case SIZE_250G -> "250g";
            case SIZE_500G -> "500g";
        };
    }
}