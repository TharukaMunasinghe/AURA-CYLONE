package com.auraceylon.auraceylon.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * Per-user notification record.
 *
 * Emitted by the admin moderation flows (farmer approvals, product
 * submissions, advertisement review, bulk order responses, order status
 * updates, complaint responses, recall notices, …) and surfaced in every
 * role's dashboard via the shared header bell and the dedicated
 * {@code /notifications} page.
 */
@Entity
@Table(name = "notifications")
public class Notification {

    /** Semantic styling tag — matches the spec's INFO / SUCCESS / WARNING / ERROR palette. */
    public enum Type { INFO, SUCCESS, WARNING, ERROR }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** The recipient. Every notification is addressed to exactly one user. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false)
    private Type type = Type.INFO;

    @Column(name = "title", nullable = false)
    private String title;

    @Column(name = "message", columnDefinition = "TEXT", nullable = false)
    private String message;

    /**
     * Optional deep link (e.g. {@code /customer/orders}, {@code /farmer/dashboard}).
     * The notifications page renders it as the "View" action when present.
     */
    @Column(name = "link_url")
    private String linkUrl;

    @Column(name = "is_read", nullable = false)
    private Boolean read = false;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() { createdAt = LocalDateTime.now(); }

    // ── Getters / Setters ──
    public Long getId()                              { return id; }
    public void setId(Long id)                       { this.id = id; }

    public User getUser()                            { return user; }
    public void setUser(User u)                      { this.user = u; }

    public Type getType()                            { return type; }
    public void setType(Type t)                      { this.type = t; }

    public String getTitle()                         { return title; }
    public void setTitle(String t)                   { this.title = t; }

    public String getMessage()                       { return message; }
    public void setMessage(String m)                 { this.message = m; }

    public String getLinkUrl()                       { return linkUrl; }
    public void setLinkUrl(String l)                 { this.linkUrl = l; }

    public Boolean getRead()                         { return read; }
    public void setRead(Boolean r)                   { this.read = r; }

    public LocalDateTime getCreatedAt()              { return createdAt; }
    public void setCreatedAt(LocalDateTime t)        { this.createdAt = t; }
}
