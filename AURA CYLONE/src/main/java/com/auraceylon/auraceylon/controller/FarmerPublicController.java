package com.auraceylon.auraceylon.controller;

import com.auraceylon.auraceylon.entity.FarmerProfile;
import com.auraceylon.auraceylon.entity.ProductSubmission;
import com.auraceylon.auraceylon.entity.User;
import com.auraceylon.auraceylon.repository.FarmerProfileRepository;
import com.auraceylon.auraceylon.repository.ProductSubmissionRepository;
import com.auraceylon.auraceylon.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.List;
import java.util.Optional;

@Controller
public class FarmerPublicController {

    @Autowired private UserRepository userRepository;
    @Autowired private FarmerProfileRepository farmerProfileRepository;
    @Autowired private ProductSubmissionRepository submissionRepository;

    // ── PUBLIC FARMER PROFILE — no login required ──
    // This is where the farmer's permanent QR code points to
    // URL: /farmer/public/FAR-2026-001
    @GetMapping("/farmer/public/{farmerCode}")
    public String farmerPublicProfile(@PathVariable String farmerCode, Model model) {

        // Find farmer by their unique code
        Optional<User> farmerOpt = userRepository.findByFarmerCode(farmerCode);

        if (farmerOpt.isEmpty()) {
            model.addAttribute("farmerCode", farmerCode);
            return "public/farmer-not-found";
        }

        User farmer = farmerOpt.get();

        // Get their full profile (bio, farm name, certifications etc)
        Optional<FarmerProfile> profileOpt = farmerProfileRepository.findByUser(farmer);

        // Get all their APPROVED active product listings
        List<ProductSubmission> products = submissionRepository
                .findByFarmerAndStatusOrderByCreatedAtDesc(farmer, ProductSubmission.Status.APPROVED);

        model.addAttribute("farmer", farmer);
        model.addAttribute("profile", profileOpt.orElse(null));
        model.addAttribute("products", products);
        model.addAttribute("productCount", products.size());
        model.addAttribute("isVerified", farmer.getIsVerified() != null && farmer.getIsVerified());

        return "public/farmer-profile";
    }
}