package com.auraceylon.auraceylon.controller;

import com.auraceylon.auraceylon.entity.Notification;
import com.auraceylon.auraceylon.entity.User;
import com.auraceylon.auraceylon.service.NotificationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import java.util.List;

/**
 * Exposes {@code notifUnread} and {@code notifLatest} on every model so any
 * dashboard / fragment that wants to render the bell can do so without each
 * controller having to remember to populate them.
 *
 * Safe for anonymous requests: when {@code user} is null both attributes are
 * empty / zero and the bell fragment gracefully hides itself.
 */
@ControllerAdvice(basePackages = "com.auraceylon.auraceylon.controller")
public class NotificationModelAdvice {

    private static final int BELL_DROPDOWN_LIMIT = 5;

    @Autowired private NotificationService notificationService;

    @ModelAttribute("notifUnread")
    public long unread(@AuthenticationPrincipal User user) {
        return user == null ? 0L : notificationService.unreadCount(user);
    }

    @ModelAttribute("notifLatest")
    public List<Notification> latest(@AuthenticationPrincipal User user) {
        return user == null ? List.of() : notificationService.latestFor(user, BELL_DROPDOWN_LIMIT);
    }
}
