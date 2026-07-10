package com.auraceylon.auraceylon.service;

import com.auraceylon.auraceylon.entity.AccountReactivationRequest;
import com.auraceylon.auraceylon.entity.Notification;
import com.auraceylon.auraceylon.entity.User;
import com.auraceylon.auraceylon.repository.AccountReactivationRequestRepository;
import com.auraceylon.auraceylon.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class AccountReactivationService {

    private final AccountReactivationRequestRepository requestRepo;
    private final UserRepository userRepository;
    private final NotificationService notificationService;

    public AccountReactivationService(AccountReactivationRequestRepository requestRepo,
                                      UserRepository userRepository,
                                      NotificationService notificationService) {
        this.requestRepo = requestRepo;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
    }

    public AccountReactivationRequest submit(String email, String message) {
        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException("Email is required");
        }
        if (message == null || message.isBlank()) {
            throw new IllegalArgumentException("Message is required");
        }

        AccountReactivationRequest r = new AccountReactivationRequest();
        r.setEmail(email.trim().toLowerCase());
        r.setMessage(message.trim());
        r.setStatus(AccountReactivationRequest.Status.PENDING);

        userRepository.findByEmail(r.getEmail()).ifPresent(r::setUser);

        AccountReactivationRequest saved = requestRepo.save(r);

        // Notify all admins
        List<User> admins = userRepository.findByRole(User.Role.ADMIN);
        String title = "Account reactivation request";
        String body = "Request from " + saved.getEmail()
                + " — " + (saved.getMessage().length() > 140 ? saved.getMessage().substring(0, 140) + "…" : saved.getMessage());
        for (User admin : admins) {
            notificationService.notify(admin, Notification.Type.WARNING,
                    title, body, "/admin/farmers");
        }
        return saved;
    }

    public List<AccountReactivationRequest> pending() {
        return requestRepo.findByStatusWithUser(AccountReactivationRequest.Status.PENDING);
    }

    public void resolveAndActivate(Long requestId, String adminNote) {
        resolveAndActivate(requestId, adminNote, true);
    }

    @Transactional
    public void resolveAndActivate(Long requestId, String adminNote, boolean activateUserIfFound) {
        if (requestId == null) throw new IllegalArgumentException("Request id required");

        AccountReactivationRequest r = requestRepo.findByIdWithUser(requestId)
                .orElseThrow(() -> new IllegalArgumentException("Request not found"));

        // Activate user if we can match
        User u = r.getUser();
        if (u == null && activateUserIfFound) {
            u = userRepository.findByEmail(r.getEmail()).orElse(null);
            if (u != null) r.setUser(u);
        }
        if (u != null && activateUserIfFound) {
            u.setIsActive(true);
            u.setDeactivationReason(null);
            userRepository.save(u);

            notificationService.success(u,
                    "Account reactivated",
                    "Your Aura Ceylon account has been reactivated. You can now sign in again.",
                    "/login");
        }

        r.setStatus(AccountReactivationRequest.Status.RESOLVED);
        r.setResolvedAt(LocalDateTime.now());
        r.setAdminNote(adminNote);
        requestRepo.save(r);
    }
}

