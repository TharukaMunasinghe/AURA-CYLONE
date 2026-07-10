package com.auraceylon.auraceylon.dto;

import java.io.Serializable;
import java.math.BigDecimal;

// Stored in HTTP session — must be Serializable
public class CartItem implements Serializable {

    private Long batchId;
    private String spiceName;
    private String batchCode;
    private String size;       // "100g", "250g", "500g"
    private Integer quantity;
    private BigDecimal unitPrice;
    private BigDecimal subtotal;
    private String farmerName;

    public CartItem() {}

    public CartItem(Long batchId, String spiceName, String batchCode,
                    String size, Integer quantity, BigDecimal unitPrice, String farmerName) {
        this.batchId = batchId;
        this.spiceName = spiceName;
        this.batchCode = batchCode;
        this.size = size;
        this.quantity = quantity;
        this.unitPrice = unitPrice;
        this.subtotal = unitPrice.multiply(new java.math.BigDecimal(quantity));
        this.farmerName = farmerName;
    }

    public void recalcSubtotal() {
        this.subtotal = unitPrice.multiply(new java.math.BigDecimal(quantity));
    }

    // ── Getters & Setters ──
    public Long getBatchId()                        { return batchId; }
    public void setBatchId(Long b)                  { this.batchId = b; }

    public String getSpiceName()                    { return spiceName; }
    public void setSpiceName(String s)              { this.spiceName = s; }

    public String getBatchCode()                    { return batchCode; }
    public void setBatchCode(String b)              { this.batchCode = b; }

    public String getSize()                         { return size; }
    public void setSize(String s)                   { this.size = s; }

    public Integer getQuantity()                    { return quantity; }
    public void setQuantity(Integer q)              { this.quantity = q; recalcSubtotal(); }

    public BigDecimal getUnitPrice()                { return unitPrice; }
    public void setUnitPrice(BigDecimal p)          { this.unitPrice = p; }

    public BigDecimal getSubtotal()                 { return subtotal; }
    public void setSubtotal(BigDecimal s)           { this.subtotal = s; }

    public String getFarmerName()                   { return farmerName; }
    public void setFarmerName(String f)             { this.farmerName = f; }

    // Unique key: batchId + size combination
    public String getCartKey() {
        return batchId + "_" + size;
    }
}