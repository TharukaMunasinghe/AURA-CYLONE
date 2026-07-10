package com.auraceylon.auraceylon.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "farmer_profiles")
public class FarmerProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    @Column(nullable = false)
    private String phone;

    @Column(nullable = false)
    private String region;

    @Column(nullable = false)
    private String nic;

    // ── NEW: Farmer story & public profile ──
    @Column(columnDefinition = "TEXT")
    private String bio; // "About the farmer" shown on trace page

    @Column(name = "profile_image_url")
    private String profileImageUrl; // farmer's photo

    @Column(name = "farm_name")
    private String farmName; // e.g. "Bandara Spice Gardens"

    @Column(name = "farming_since")
    private Integer farmingSince; // year, e.g. 2008

    @Column(name = "farm_size_acres")
    private String farmSizeAcres;

    @Column(name = "speciality_spices")
    private String specialitySpices; // comma-separated e.g. "Cinnamon, Pepper"

    // ── Certifications (stored as simple list) ──
    @ElementCollection
    @CollectionTable(name = "farmer_certifications", joinColumns = @JoinColumn(name = "farmer_profile_id"))
    @Column(name = "certification_url")
    private List<String> certificationUrls = new ArrayList<>();

    @ElementCollection
    @CollectionTable(name = "farmer_certification_names", joinColumns = @JoinColumn(name = "farmer_profile_id"))
    @Column(name = "certification_name")
    private List<String> certificationNames = new ArrayList<>();

    // ── Legacy single cert (keep for backward compat) ──
    @Column(name = "certification_url")
    private String certificationUrl;

    @Column(name = "is_approved")
    private Boolean isApproved = false;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() { createdAt = LocalDateTime.now(); }

    // ── Getters & Setters ──
    public Long getId()                                { return id; }
    public void setId(Long id)                         { this.id = id; }

    public User getUser()                              { return user; }
    public void setUser(User u)                        { this.user = u; }

    public String getPhone()                           { return phone; }
    public void setPhone(String p)                     { this.phone = p; }

    public String getRegion()                          { return region; }
    public void setRegion(String r)                    { this.region = r; }

    public String getNic()                             { return nic; }
    public void setNic(String n)                       { this.nic = n; }

    public String getBio()                             { return bio; }
    public void setBio(String b)                       { this.bio = b; }

    public String getProfileImageUrl()                 { return profileImageUrl; }
    public void setProfileImageUrl(String u)           { this.profileImageUrl = u; }

    public String getFarmName()                        { return farmName; }
    public void setFarmName(String n)                  { this.farmName = n; }

    public Integer getFarmingSince()                   { return farmingSince; }
    public void setFarmingSince(Integer y)             { this.farmingSince = y; }

    public String getFarmSizeAcres()                   { return farmSizeAcres; }
    public void setFarmSizeAcres(String s)             { this.farmSizeAcres = s; }

    public String getSpecialitySpices()                { return specialitySpices; }
    public void setSpecialitySpices(String s)          { this.specialitySpices = s; }

    public List<String> getCertificationUrls()         { return certificationUrls; }
    public void setCertificationUrls(List<String> l)   { this.certificationUrls = l; }

    public List<String> getCertificationNames()        { return certificationNames; }
    public void setCertificationNames(List<String> l)  { this.certificationNames = l; }

    public String getCertificationUrl()                { return certificationUrl; }
    public void setCertificationUrl(String u)          { this.certificationUrl = u; }

    public Boolean getIsApproved()                     { return isApproved; }
    public void setIsApproved(Boolean a)               { this.isApproved = a; }

    public LocalDateTime getCreatedAt()                { return createdAt; }
    public void setCreatedAt(LocalDateTime t)          { this.createdAt = t; }
}