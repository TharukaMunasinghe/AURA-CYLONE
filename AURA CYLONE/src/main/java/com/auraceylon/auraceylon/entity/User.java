package com.auraceylon.auraceylon.entity;

import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.*;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

@Entity
@Table(name = "users")
public class User implements UserDetails {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "full_name", nullable = false)
    private String fullName;

    @Column(name = "email", nullable = false, unique = true)
    private String email;

    @Column(name = "password", nullable = false)
    private String password;

    @Enumerated(EnumType.STRING)
    @Column(name = "role", nullable = false)
    private User.Role role;

    @Column(name = "is_active")
    private Boolean isActive = true;

    // ── NEW: deactivation reason shown to user on login ──
    @Column(name = "deactivation_reason")
    private String deactivationReason;

    // ── NEW: unique farmer code e.g. FAR-2026-001 (only for FARMER role) ──
    @Column(name = "farmer_code", unique = true)
    private String farmerCode;

    // ── NEW: path to farmer's permanent QR code PNG ──
    @Column(name = "qr_code_path")
    private String qrCodePath;

    // ── NEW: verification status (replaces premium membership for farmers) ──
    @Column(name = "is_verified")
    private Boolean isVerified = false;

    // ── NEW: promo/referral code for customers (e.g. DI42) ──
    @Column(name = "promo_code", unique = true)
    private String promoCode;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }

    public enum Role {
        ADMIN, FARMER, CUSTOMER, BULK_BUYER
    }

    // ── UserDetails methods (Spring Security) ──
    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + this.role.name()));
    }

    @Override public String getUsername()                { return this.email; }
    @Override public boolean isAccountNonExpired()       { return true; }
    @Override public boolean isAccountNonLocked()        { return true; }
    @Override public boolean isCredentialsNonExpired()   { return true; }
    @Override
    public boolean isEnabled() {
        // Always return true here — account deactivation is handled
        // in UserDetailsServiceImpl which throws DisabledException
        // with the reason message before Spring Security checks this
        return true;
    }

    // ── Getters & Setters ──
    public Long getId()                                  { return id; }
    public void setId(Long id)                           { this.id = id; }

    public String getFullName()                          { return fullName; }
    public void setFullName(String fullName)             { this.fullName = fullName; }

    public String getEmail()                             { return email; }
    public void setEmail(String email)                   { this.email = email; }

    public String getPassword()                          { return password; }
    public void setPassword(String password)             { this.password = password; }

    public Role getRole()                                { return role; }
    public void setRole(Role role)                       { this.role = role; }

    public Boolean getIsActive()                         { return isActive; }
    public void setIsActive(Boolean isActive)            { this.isActive = isActive; }

    public String getDeactivationReason()                { return deactivationReason; }
    public void setDeactivationReason(String r)          { this.deactivationReason = r; }

    public String getFarmerCode()                        { return farmerCode; }
    public void setFarmerCode(String c)                  { this.farmerCode = c; }

    public String getQrCodePath()                        { return qrCodePath; }
    public void setQrCodePath(String q)                  { this.qrCodePath = q; }

    public Boolean getIsVerified()                       { return isVerified; }
    public void setIsVerified(Boolean v)                 { this.isVerified = v; }

    public String getPromoCode()                         { return promoCode; }
    public void setPromoCode(String c)                   { this.promoCode = c; }

    public LocalDateTime getCreatedAt()                  { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt)    { this.createdAt = createdAt; }
}