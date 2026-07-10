package com.auraceylon.auraceylon.service;

import com.auraceylon.auraceylon.entity.User;
import com.auraceylon.auraceylon.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class UserDetailsServiceImpl implements UserDetailsService {

    @Autowired
    private UserRepository userRepository;

    // ── Called by Spring Security on every login attempt ──
    // We store the deactivation reason on the user object itself
    // so the failureHandler in SecurityConfig can read it from the request
    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new UsernameNotFoundException(
                        "No user found with email: " + email));

        // ── If account is deactivated, throw DisabledException ──
        // Spring Boot 3 / Spring Security 6 properly routes this
        // through the failureHandler as a DisabledException
        if (Boolean.FALSE.equals(user.getIsActive())) {
            String reason = user.getDeactivationReason();
            String message = (reason != null && !reason.isBlank())
                    ? reason
                    : "Your account has been deactivated. Please contact admin.";
            throw new DisabledException(message);
        }

        return user;
    }
}