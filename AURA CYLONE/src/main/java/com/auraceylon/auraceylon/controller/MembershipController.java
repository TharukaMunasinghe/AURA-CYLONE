package com.auraceylon.auraceylon.controller;

import com.auraceylon.auraceylon.entity.Membership;
import com.auraceylon.auraceylon.entity.User;
import com.auraceylon.auraceylon.repository.UserRepository;
import com.auraceylon.auraceylon.service.MembershipService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
@RequestMapping("/membership")
public class MembershipController {

    @Autowired private MembershipService membershipService;
    @Autowired private UserRepository userRepository;

    private User getCurrentUser(Authentication auth) {
        return userRepository.findByEmail(auth.getName()).orElseThrow();
    }

    // ── Helper: check if this role is eligible for membership ──
    // Only CUSTOMER and BULK_BUYER can subscribe — not FARMER or ADMIN
    private boolean isEligible(User user) {
        return user.getRole() == User.Role.CUSTOMER
                || user.getRole() == User.Role.BULK_BUYER;
    }

    // ── MEMBERSHIP UPGRADE PAGE ──
    @GetMapping
    public String membershipPage(Authentication auth, Model model) {
        User user = getCurrentUser(auth);

        // Block farmers and admins — redirect them away
        if (!isEligible(user)) {
            return "redirect:/";
        }

        boolean isPremium = membershipService.isPremium(user);
        model.addAttribute("isPremium", isPremium);
        model.addAttribute("monthlyPrice", MembershipService.MONTHLY_PRICE);
        model.addAttribute("annualPrice",  MembershipService.ANNUAL_PRICE);
        model.addAttribute("user", user);

        // Pass role-specific benefits to template
        model.addAttribute("isBulkBuyer",
                user.getRole() == User.Role.BULK_BUYER);

        if (isPremium) {
            model.addAttribute("membership",
                    membershipService.getMembership(user).orElse(null));
        }
        return "membership/upgrade";
    }

    // ── PAYMENT PAGE ──
    @GetMapping("/payment")
    public String paymentPage(@RequestParam String plan,
                              Authentication auth, Model model) {
        User user = getCurrentUser(auth);

        // Block ineligible roles
        if (!isEligible(user)) return "redirect:/";

        // Redirect if already premium
        if (membershipService.isPremium(user)) return "redirect:/membership";

        boolean isAnnual = plan.equalsIgnoreCase("ANNUAL");
        model.addAttribute("plan", plan.toUpperCase());
        model.addAttribute("price", isAnnual
                ? MembershipService.ANNUAL_PRICE
                : MembershipService.MONTHLY_PRICE);
        model.addAttribute("user", user);
        return "membership/payment";
    }

    // ── PROCESS PAYMENT → ACTIVATE MEMBERSHIP ──
    @PostMapping("/activate")
    public String activate(
            @RequestParam String plan,
            @RequestParam String cardNumber,
            @RequestParam String expiry,
            @RequestParam String cvv,
            Authentication auth,
            Model model) {

        User user = getCurrentUser(auth);
        if (!isEligible(user)) return "redirect:/";

        Membership.Plan membershipPlan = plan.equalsIgnoreCase("ANNUAL")
                ? Membership.Plan.ANNUAL : Membership.Plan.MONTHLY;

        // Basic card validation — simulated payment
        if (cardNumber == null || cardNumber.replaceAll("\\s", "").length() < 12) {
            model.addAttribute("error", "Invalid card number. Please try again.");
            model.addAttribute("plan", plan);
            model.addAttribute("price", membershipPlan == Membership.Plan.ANNUAL
                    ? MembershipService.ANNUAL_PRICE : MembershipService.MONTHLY_PRICE);
            model.addAttribute("user", user);
            return "membership/payment";
        }

        Membership membership = membershipService.activate(user, membershipPlan);
        return "redirect:/membership/success?txn=" + membership.getTransactionId();
    }

    // ── SUCCESS PAGE ──
    @GetMapping("/success")
    public String success(@RequestParam String txn,
                          Authentication auth, Model model) {
        User user = getCurrentUser(auth);
        model.addAttribute("membership",
                membershipService.getMembership(user).orElse(null));
        model.addAttribute("txn", txn);
        return "membership/success";
    }

    // ── CANCEL MEMBERSHIP ──
    @PostMapping("/cancel")
    public String cancel(Authentication auth) {
        membershipService.cancel(getCurrentUser(auth));
        return "redirect:/membership?cancelled=true";
    }
}