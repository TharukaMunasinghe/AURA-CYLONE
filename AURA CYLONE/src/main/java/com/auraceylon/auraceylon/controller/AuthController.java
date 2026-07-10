package com.auraceylon.auraceylon.controller;

import com.auraceylon.auraceylon.entity.User;
import com.auraceylon.auraceylon.repository.UserRepository;
import com.auraceylon.auraceylon.service.FarmerQRService;
import com.auraceylon.auraceylon.service.PromoCodeService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
public class AuthController {

    @Autowired private UserRepository userRepository;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private FarmerQRService farmerQRService;
    @Autowired private PromoCodeService promoCodeService;

    @GetMapping("/login")
    public String showLogin() {
        return "public/login";
    }

    @GetMapping("/register")
    public String showRegister() {
        return "public/register";
    }

    @PostMapping("/register")
    public String handleRegister(
            @RequestParam String fullName,
            @RequestParam String email,
            @RequestParam String password,
            @RequestParam String role,
            Model model) {

        if (userRepository.existsByEmail(email)) {
            model.addAttribute("error", "An account with that email already exists.");
            return "public/register";
        }

        User.Role userRole;
        try {
            userRole = User.Role.valueOf(role);
        } catch (IllegalArgumentException e) {
            model.addAttribute("error", "Invalid role selected.");
            return "public/register";
        }

        if (userRole == User.Role.ADMIN) {
            model.addAttribute("error", "Admin accounts cannot be self-registered.");
            return "public/register";
        }

        User newUser = new User();
        newUser.setFullName(fullName);
        newUser.setEmail(email);
        newUser.setPassword(passwordEncoder.encode(password));
        newUser.setRole(userRole);
        newUser.setIsActive(true);

        // ── If registering as CUSTOMER, generate promo code ──
        if (userRole == User.Role.CUSTOMER) {
            newUser.setPromoCode(promoCodeService.generateForCustomerName(fullName));
        }
        userRepository.save(newUser);

        // ── If registering as FARMER, auto-generate their permanent QR code ──
        if (userRole == User.Role.FARMER) {
            farmerQRService.generateFarmerQR(newUser);
        }

        return "redirect:/login?registered=true";
    }
}