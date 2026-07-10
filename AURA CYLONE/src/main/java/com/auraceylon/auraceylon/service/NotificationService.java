package com.auraceylon.auraceylon.service;

import com.auraceylon.auraceylon.entity.Notification;
import com.auraceylon.auraceylon.entity.User;
import com.auraceylon.auraceylon.repository.NotificationRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Thin service around {@link NotificationRepository}. Every admin moderation
 * action that affects another user goes through here so we have one place to
 * reason about what gets sent and when.
 *
 * All {@code notify*} helpers are null-safe — if the target user is missing
 * (e.g. an anonymous bulk request) the call is silently dropped rather than
 * blowing up the calling flow.
 */
@Service
public class NotificationService {

    @Autowired private NotificationRepository notificationRepository;

    // ── Emit ────────────────────────────────────────────────────────────

    public Notification notify(User user, Notification.Type type,
                               String title, String message, String linkUrl) {
        if (user == null || title == null || message == null) return null;
        Notification n = new Notification();
        n.setUser(user);
        n.setType(type == null ? Notification.Type.INFO : type);
        n.setTitle(title);
        n.setMessage(message);
        n.setLinkUrl(linkUrl);
        n.setRead(false);
        return notificationRepository.save(n);
    }

    public Notification info(User u, String t, String m, String link)    { return notify(u, Notification.Type.INFO,    t, m, link); }
    public Notification success(User u, String t, String m, String link) { return notify(u, Notification.Type.SUCCESS, t, m, link); }
    public Notification warning(User u, String t, String m, String link) { return notify(u, Notification.Type.WARNING, t, m, link); }
    public Notification error(User u, String t, String m, String link)   { return notify(u, Notification.Type.ERROR,   t, m, link); }

    // ── Read ────────────────────────────────────────────────────────────

    public List<Notification> listFor(User user) {
        if (user == null) return List.of();
        return notificationRepository.findByUserOrderByCreatedAtDesc(user);
    }

    /** Used by the header bell — capped to keep the dropdown short. */
    public List<Notification> latestFor(User user, int limit) {
        if (user == null) return List.of();
        return notificationRepository.findByUserOrderByCreatedAtDesc(
                user, PageRequest.of(0, Math.max(1, limit)));
    }

    public long unreadCount(User user) {
        if (user == null) return 0L;
        return notificationRepository.countByUserAndReadFalse(user);
    }

    // ── Mutate ──────────────────────────────────────────────────────────

    public void markRead(Long id, User user) {
        if (id == null || user == null) return;
        notificationRepository.findById(id).ifPresent(n -> {
            if (n.getUser() != null && n.getUser().getId().equals(user.getId())
                    && !Boolean.TRUE.equals(n.getRead())) {
                n.setRead(true);
                notificationRepository.save(n);
            }
        });
    }

    public void markAllRead(User user) {
        if (user == null) return;
        List<Notification> unread = notificationRepository
                .findByUserAndReadFalseOrderByCreatedAtDesc(user);
        unread.forEach(n -> n.setRead(true));
        notificationRepository.saveAll(unread);
    }
}
