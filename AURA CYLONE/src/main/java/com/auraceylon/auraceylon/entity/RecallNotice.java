package com.auraceylon.auraceylon.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * Admin-managed product-issue / recall notice attached to a specific Batch.
 * When active, the public trace pages show a coloured banner so buyers of
 * the affected batch are warned about authenticity or quality concerns.
 */
@Entity
@Table(name = "recall_notices")
public class RecallNotice {

    public enum Severity { NOTICE, WARNING, RECALL }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "batch_id", nullable = false)
    private Batch batch;

    @Enumerated(EnumType.STRING)
    @Column(name = "severity", nullable = false)
    private Severity severity = Severity.NOTICE;

    @Column(name = "title", nullable = false)
    private String title;

    @Column(name = "message", columnDefinition = "TEXT", nullable = false)
    private String message;

    /** FALSE once admin closes / resolves the notice. */
    @Column(name = "is_active", nullable = false)
    private Boolean active = true;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by_id")
    private User createdBy;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "resolved_at")
    private LocalDateTime resolvedAt;

    @PrePersist
    protected void onCreate() { createdAt = LocalDateTime.now(); }

    // ── Getters / Setters ──
    public Long getId()                         { return id; }
    public void setId(Long id)                  { this.id = id; }

    public Batch getBatch()                     { return batch; }
    public void setBatch(Batch b)               { this.batch = b; }

    public Severity getSeverity()               { return severity; }
    public void setSeverity(Severity s)         { this.severity = s; }

    public String getTitle()                    { return title; }
    public void setTitle(String t)              { this.title = t; }

    public String getMessage()                  { return message; }
    public void setMessage(String m)            { this.message = m; }

    public Boolean getActive()                  { return active; }
    public void setActive(Boolean a)            { this.active = a; }

    public User getCreatedBy()                  { return createdBy; }
    public void setCreatedBy(User u)            { this.createdBy = u; }

    public LocalDateTime getCreatedAt()         { return createdAt; }
    public void setCreatedAt(LocalDateTime t)   { this.createdAt = t; }

    public LocalDateTime getResolvedAt()        { return resolvedAt; }
    public void setResolvedAt(LocalDateTime t)  { this.resolvedAt = t; }
}
