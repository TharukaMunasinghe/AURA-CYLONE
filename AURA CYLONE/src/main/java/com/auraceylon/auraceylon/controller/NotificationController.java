package com.auraceylon.auraceylon.controller;

import com.auraceylon.auraceylon.entity.User;
import com.auraceylon.auraceylon.service.NotificationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * Shared inbox for every authenticated role. Each user only ever sees their
 * own notifications — admin cannot read a farmer's feed and vice versa.
 */
@Controller
public class NotificationController {

    @Autowired private NotificationService notificationService;

    @GetMapping("/notifications")
    public String inbox(@AuthenticationPrincipal User user, Model model) {
        model.addAttribute("notifications", notificationService.listFor(user));
        model.addAttribute("unreadCount",   notificationService.unreadCount(user));
        return "shared/notifications";
    }

    @PostMapping("/notifications/{id}/read")
    public String markRead(@PathVariable Long id,
                           @AuthenticationPrincipal User user,
                           @RequestParam(required = false) String redirect) {
        notificationService.markRead(id, user);
        if (redirect != null && !redirect.isBlank() && redirect.startsWith("/")) {
            return "redirect:" + redirect;
        }
        return "redirect:/notifications";
    }

    @PostMapping("/notifications/mark-all-read")
    public String markAllRead(@AuthenticationPrincipal User user) {
        notificationService.markAllRead(user);
        return "redirect:/notifications";
    }
}
