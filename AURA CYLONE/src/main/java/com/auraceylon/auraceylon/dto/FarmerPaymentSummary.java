package com.auraceylon.auraceylon.dto;

import java.math.BigDecimal;
import java.math.RoundingMode;

public class FarmerPaymentSummary {

    private Long farmerId;
    private String farmerName;
    private String farmerEmail;
    private String region;
    private int totalSubmissions;       // how many approved supplies
    private BigDecimal totalValueLKR;   // pricePerKg × quantityKg (sum)
    private BigDecimal commissionLKR;   // 15% of totalValue
    private BigDecimal payableLKR;      // 85% — what farmer receives
    private boolean paid;

    private static final BigDecimal COMMISSION_RATE = new BigDecimal("0.15");

    public FarmerPaymentSummary(Long farmerId, String farmerName, String farmerEmail,
                                String region, int totalSubmissions, BigDecimal totalValueLKR,
                                boolean paid) {
        this.farmerId         = farmerId;
        this.farmerName       = farmerName;
        this.farmerEmail      = farmerEmail;
        this.region           = region;
        this.totalSubmissions = totalSubmissions;
        this.totalValueLKR    = totalValueLKR.setScale(2, RoundingMode.HALF_UP);
        this.commissionLKR    = totalValueLKR.multiply(COMMISSION_RATE).setScale(2, RoundingMode.HALF_UP);
        this.payableLKR       = totalValueLKR.subtract(this.commissionLKR).setScale(2, RoundingMode.HALF_UP);
        this.paid             = paid;
    }

    public Long getFarmerId()          { return farmerId; }
    public String getFarmerName()      { return farmerName; }
    public String getFarmerEmail()     { return farmerEmail; }
    public String getRegion()          { return region; }
    public int getTotalSubmissions()   { return totalSubmissions; }
    public BigDecimal getTotalValueLKR()  { return totalValueLKR; }
    public BigDecimal getCommissionLKR()  { return commissionLKR; }
    public BigDecimal getPayableLKR()     { return payableLKR; }
    public boolean isPaid()            { return paid; }
    public void setPaid(boolean paid)  { this.paid = paid; }
}