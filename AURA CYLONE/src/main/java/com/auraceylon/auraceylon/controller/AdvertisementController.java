package com.auraceylon.auraceylon.controller;

import com.auraceylon.auraceylon.config.UploadPaths;
import com.auraceylon.auraceylon.entity.Advertisement;
import com.auraceylon.auraceylon.entity.User;
import com.auraceylon.auraceylon.repository.UserRepository;
import com.auraceylon.auraceylon.service.AdvertisementService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.UUID;

@Controller
public class AdvertisementController {

    private static final Logger log = LoggerFactory.getLogger(AdvertisementController.class);

    @Autowired private AdvertisementService adService;
    @Autowired private UserRepository userRepository;

    // ── Helper: get current logged-in user ──
    private User getCurrentUser(Authentication auth) {
        return userRepository.findByEmail(auth.getName()).orElseThrow();
    }

    // ── Helper: save uploaded banner image ──
    private String saveBanner(MultipartFile file) throws IOException {
        if (file == null || file.isEmpty()) return null;

        Path dir = UploadPaths.staticUploadsRoot().resolve("ad-banners");
        Files.createDirectories(dir);

        String original = file.getOriginalFilename();
        String safeBase = "banner.jpg";
        if (original != null && !original.isBlank()) {
            Path leaf = Paths.get(original).getFileName();
            if (leaf != null) {
                String name = leaf.toString().replaceAll("[^a-zA-Z0-9._-]", "_");
                if (!name.isBlank()) {
                    safeBase = name;
                }
            }
        }

        String filename = UUID.randomUUID() + "_" + safeBase;
        Path target = dir.resolve(filename).normalize();
        Path baseNorm = dir.normalize();
        if (!target.startsWith(baseNorm)) {
            throw new IOException("Invalid upload path");
        }
        try (InputStream in = file.getInputStream()) {
            Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
        }
        log.info("Saved ad banner to {} (public URL /uploads/ad-banners/{})", target, filename);
        return "/uploads/ad-banners/" + filename;
    }

    // ── USER: View ad submission form ──
    @GetMapping("/ads/create")
    public String createAdPage(Model model) {
        // Pass duration options with their fees for the form
        model.addAttribute("durations", Advertisement.Duration.values());
        return "ads/create-ad";
    }

    // ── USER: Submit new advertisement ──
    @PostMapping("/ads/create")
    public String submitAd(
            Authentication auth,
            @RequestParam String title,
            @RequestParam String description,
            @RequestParam String category,
            @RequestParam String duration,
            @RequestParam("banner") MultipartFile banner,
            RedirectAttributes ra) {

        User user = getCurrentUser(auth);

        if (banner.isEmpty()) {
            ra.addFlashAttribute("error",
                    "Please choose a banner image — it is shown in the shop pop-up and featured strip.");
            return "redirect:/ads/create";
        }

        Advertisement ad = new Advertisement();
        ad.setUser(user);
        ad.setTitle(title);
        ad.setDescription(description);
        ad.setCategory(category);
        // Always start as PENDING; admin must approve before going live.
        ad.setStatus(Advertisement.Status.PENDING);
        ad.setStartDate(null);
        ad.setEndDate(null);

        // Set duration and fee from enum
        Advertisement.Duration dur = Advertisement.Duration.valueOf(duration);
        ad.setDuration(dur);
        ad.setFeePaid(dur.getFee());

        // Generate a fake transaction ID for the payment
        ad.setTransactionId("AD-TXN-" +
                UUID.randomUUID().toString().substring(0, 8).toUpperCase());

        try {
            String bannerUrl = saveBanner(banner);
            if (bannerUrl != null) {
                ad.setBannerUrl(bannerUrl);
            }
        } catch (IOException ex) {
            log.warn("Could not store ad banner: {}", ex.getMessage());
            ra.addFlashAttribute("warning",
                    "Ad submitted, but the banner image could not be saved. You can edit and re-upload from My Ads when that option is available, or submit a new ad with a smaller image.");
        }

        adService.submitAd(ad);

        ra.addFlashAttribute("success",
                "Advertisement submitted! Admin will review it shortly.");
        return "redirect:/ads/my-ads";
    }

    // ── USER: View their own ads and status ──
    @GetMapping("/ads/my-ads")
    public String myAds(Authentication auth, Model model) {
        User user = getCurrentUser(auth);
        model.addAttribute("ads", adService.getAdsByUser(user));
        return "ads/my-ads";
    }

    // ── ADMIN: View all advertisements ──
    @GetMapping("/admin/advertisements")
    public String adminAds(Model model) {
        model.addAttribute("ads", adService.getAllAds());
        model.addAttribute("pendingCount", adService.countPendingAds());
        model.addAttribute("activeCount", adService.countActiveAds());
        model.addAttribute("totalRevenue", adService.totalAdRevenue());
        return "admin/advertisements";
    }

    // ── ADMIN: Approve an ad ──
    @PostMapping("/admin/advertisements/{id}/approve")
    public String approveAd(@PathVariable Long id, RedirectAttributes ra) {
        adService.approveAd(id);
        ra.addFlashAttribute("success", "Advertisement approved and is now live.");
        return "redirect:/admin/advertisements";
    }

    // ── ADMIN: Reject an ad with reason ──
    @PostMapping("/admin/advertisements/{id}/reject")
    public String rejectAd(@PathVariable Long id,
                           @RequestParam String reason,
                           RedirectAttributes ra) {
        adService.rejectAd(id, reason);
        ra.addFlashAttribute("success", "Advertisement rejected.");
        return "redirect:/admin/advertisements";
    }

    // ── ADMIN: Suspend an active ad ──
    @PostMapping("/admin/advertisements/{id}/suspend")
    public String suspendAd(@PathVariable Long id, RedirectAttributes ra) {
        adService.suspendAd(id);
        ra.addFlashAttribute("success", "Advertisement suspended.");
        return "redirect:/admin/advertisements";
    }
}