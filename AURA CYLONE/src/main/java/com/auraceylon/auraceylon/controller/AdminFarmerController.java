package com.auraceylon.auraceylon.controller;

import com.auraceylon.auraceylon.dto.FarmerPaymentSummary;
import com.auraceylon.auraceylon.entity.AccountReactivationRequest;
import com.auraceylon.auraceylon.service.AccountReactivationService;
import com.auraceylon.auraceylon.entity.User;
import com.auraceylon.auraceylon.repository.UserRepository;
import com.auraceylon.auraceylon.service.BatchService;
import com.auraceylon.auraceylon.service.FarmerQRService;
import com.auraceylon.auraceylon.service.FarmerService;
import com.auraceylon.auraceylon.service.NotificationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Objects;
import java.util.Map;
import java.util.Optional;

@Controller
@RequestMapping("/admin")
public class AdminFarmerController {

    @Autowired private FarmerService farmerService;
    @Autowired private UserRepository userRepository;
    @Autowired private FarmerQRService farmerQRService;
    @Autowired private BatchService batchService;
    @Autowired private NotificationService notificationService;
    @Autowired private AccountReactivationService accountReactivationService;

    // ── ADMIN: FARMER PAYMENT MANAGEMENT ──
    @GetMapping("/farmers/payments")
    public String farmerPayments(Model model) {
        List<FarmerPaymentSummary> summaries = farmerService.getAllFarmerPaymentSummaries();
        model.addAttribute("summaries", summaries);

        // Totals computed server-side — Thymeleaf cannot evaluate Java Stream APIs in ${...}
        BigDecimal totalSupplyValue = summaries.stream()
                .map(FarmerPaymentSummary::getTotalValueLKR)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalCommission = summaries.stream()
                .map(FarmerPaymentSummary::getCommissionLKR)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalPayable = summaries.stream()
                .map(FarmerPaymentSummary::getPayableLKR)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        model.addAttribute("totalSupplyValueLKR", totalSupplyValue);
        model.addAttribute("totalCommissionLKR", totalCommission);
        model.addAttribute("totalPayableLKR", totalPayable);

        return "admin/farmer-payments";
    }

    // ── ADMIN: VIEW ALL FARMERS + THEIR SUBMISSIONS ──
    @GetMapping("/farmers")
    public String farmers(Model model) {
        var submissions = farmerService.getAllSubmissions();
        List<AccountReactivationRequest> pendingReqs = accountReactivationService.pending();
        Map<Long, AccountReactivationRequest> reqByUserId = new HashMap<>();
        for (AccountReactivationRequest r : pendingReqs) {
            if (r.getUser() != null && r.getUser().getId() != null) {
                reqByUserId.put(r.getUser().getId(), r);
            }
        }
        model.addAttribute("farmers",     farmerService.getAllFarmerProfiles());
        model.addAttribute("pending",     farmerService.getPendingFarmerProfiles().size());
        model.addAttribute("submissions", submissions);
        model.addAttribute("pendingSubs", farmerService.getPendingSubmissions().size());
        model.addAttribute("reactivationRequests", pendingReqs);
        model.addAttribute("reactivationRequestByUserId", reqByUserId);
        // Map of submission.id → Batch so the template can show each product's QR code
        model.addAttribute("batchBySub",  batchService.buildSubmissionBatchMap(submissions));
        return "admin/farmers";
    }

    // ── APPROVE FARMER PROFILE ──
    // Farmer can now submit products after this
    @PostMapping("/farmers/{id}/approve")
    @ResponseBody
    public ResponseEntity<?> approveFarmer(@PathVariable Long id) {
        farmerService.approveFarmer(id);
        return ResponseEntity.ok(Map.of("success", true));
    }

    // ── REJECT FARMER PROFILE ──
    @PostMapping("/farmers/{id}/reject")
    @ResponseBody
    public ResponseEntity<?> rejectFarmer(@PathVariable Long id) {
        farmerService.rejectFarmer(id);
        return ResponseEntity.ok(Map.of("success", true));
    }

    // ── VERIFY FARMER (Merit-based — admin grants after reviewing docs) ──
    // This is different from approval — verification means the farmer has been
    // thoroughly checked and earns the ✓ Verified badge on their public profile
    @PostMapping("/farmers/{profileId}/verify")
    public String verifyFarmer(@PathVariable Long profileId,
                               RedirectAttributes ra) {
        // Get the user linked to this farmer profile
        farmerService.getProfileById(profileId).ifPresent(profile -> {
            // Use FarmerQRService to mark this farmer as verified
            farmerQRService.verifyFarmer(profile.getUser());
            notificationService.success(profile.getUser(),
                    "Verified farmer status granted",
                    "Congratulations — you've been granted the Verified badge on your public profile. "
                            + "Buyers will see this trust indicator on every product you list.",
                    "/farmer/dashboard");
        });
        ra.addFlashAttribute("success", "Farmer has been granted Verified status.");
        return "redirect:/admin/farmers";
    }

    // ── REVOKE FARMER VERIFICATION ──
    // Admin can remove verified status if farmer breaches quality standards
    @PostMapping("/farmers/{profileId}/revoke-verify")
    public String revokeVerification(@PathVariable Long profileId,
                                     RedirectAttributes ra) {
        farmerService.getProfileById(profileId).ifPresent(profile -> {
            User farmer = profile.getUser();
            farmer.setIsVerified(false);
            userRepository.save(farmer);
            notificationService.warning(farmer,
                    "Verified badge revoked",
                    "Your Verified farmer status has been revoked. Please contact admin support "
                            + "if you'd like to understand the reason or work toward reinstatement.",
                    "/farmer/dashboard");
        });
        ra.addFlashAttribute("success", "Farmer verification has been revoked.");
        return "redirect:/admin/farmers";
    }

    // ── DEACTIVATE USER ACCOUNT WITH REASON ──
    // Farmer sees this reason when they try to log in
    @PostMapping("/users/{userId}/deactivate")
    public String deactivateUser(@PathVariable Long userId,
                                 @RequestParam String reason,
                                 RedirectAttributes ra) {
        userRepository.findById(userId).ifPresent(user -> {
            user.setIsActive(false);
            // Store the reason so it shows on the login page
            user.setDeactivationReason(reason);
            userRepository.save(user);
        });
        ra.addFlashAttribute("success", "Account deactivated.");
        return "redirect:/admin/users";
    }

    // ── REACTIVATE USER ACCOUNT ──
    @PostMapping("/users/{userId}/activate")
    public String activateUser(@PathVariable Long userId,
                               RedirectAttributes ra) {
        userRepository.findById(userId).ifPresent(user -> {
            user.setIsActive(true);
            // Clear the deactivation reason when reactivating
            user.setDeactivationReason(null);
            userRepository.save(user);
        });
        ra.addFlashAttribute("success", "Account reactivated.");
        return "redirect:/admin/users";
    }

    // Same actions but keep admin on Farmer Management page
    @PostMapping("/farmers/users/{userId}/deactivate")
    public String deactivateUserFromFarmers(@PathVariable Long userId,
                                            @RequestParam String reason,
                                            RedirectAttributes ra) {
        userRepository.findById(userId).ifPresent(user -> {
            user.setIsActive(false);
            user.setDeactivationReason(reason);
            userRepository.save(user);
        });
        ra.addFlashAttribute("success", "Account deactivated.");
        return "redirect:/admin/farmers";
    }

    @PostMapping("/farmers/users/{userId}/activate")
    public String activateUserFromFarmers(@PathVariable Long userId,
                                          RedirectAttributes ra) {
        userRepository.findById(userId).ifPresent(user -> {
            user.setIsActive(true);
            user.setDeactivationReason(null);
            userRepository.save(user);
        });
        ra.addFlashAttribute("success", "Account reactivated.");
        return "redirect:/admin/farmers";
    }

    // ── Reactivation requests: resolve + (if possible) activate user ──
    @PostMapping("/reactivation-requests/{id}/activate")
    public String activateFromRequest(@PathVariable Long id,
                                      @RequestParam(value = "adminNote", required = false) String adminNote,
                                      RedirectAttributes ra) {
        try {
            accountReactivationService.resolveAndActivate(id, adminNote);
            ra.addFlashAttribute("success", "Reactivation request resolved.");
        } catch (Exception ex) {
            ra.addFlashAttribute("error", ex.getMessage() == null ? "Could not resolve request." : ex.getMessage());
        }
        return "redirect:/admin/farmers";
    }

    // ── APPROVE PRODUCT SUBMISSION ──
    // finalPrice is optional — if admin leaves it blank, the service falls back
    // to the farmer's originally quoted price per kg.
    @PostMapping("/submissions/{id}/approve")
    public String approveSubmission(@PathVariable Long id,
                                    @RequestParam(value = "finalPrice", required = false) BigDecimal finalPrice,
                                    RedirectAttributes ra) {
        try {
            farmerService.approveSubmission(id, finalPrice);
            ra.addFlashAttribute("success",
                    "Submission approved. A catalogue product, published batch, and batch trace QR were created.");
            return "redirect:/admin/farmers?productApproved=true";
        } catch (Exception ex) {
            String msg = ex.getMessage();
            ra.addFlashAttribute("error",
                    (msg != null && !msg.isBlank()) ? msg : "Could not approve submission or create the batch.");
            return "redirect:/admin/farmers";
        }
    }

    // ── REJECT PRODUCT SUBMISSION WITH REASON ──
    // Reason is stored and shown to farmer on their dashboard
    @PostMapping("/submissions/{id}/reject")
    @ResponseBody
    public ResponseEntity<?> rejectSubmission(@PathVariable Long id,
                                              @RequestBody Map<String, String> body) {
        farmerService.rejectSubmission(id, body.getOrDefault("notes", ""));
        return ResponseEntity.ok(Map.of("success", true));
    }
}