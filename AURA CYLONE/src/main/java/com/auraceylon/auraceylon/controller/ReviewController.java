package com.auraceylon.auraceylon.controller;

import com.auraceylon.auraceylon.entity.User;
import com.auraceylon.auraceylon.repository.UserRepository;
import com.auraceylon.auraceylon.service.ReviewService;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/**
 * Customer endpoint for submitting a product review. Reviews are anchored
 * to a ProductSubmission but displayed aggregated on the canonical spice
 * detail page.
 */
@Controller
@RequestMapping("/customer/reviews")
public class ReviewController {

    private final ReviewService reviewService;
    private final UserRepository userRepository;

    public ReviewController(ReviewService reviewService,
                            UserRepository userRepository) {
        this.reviewService = reviewService;
        this.userRepository = userRepository;
    }

    @PostMapping("/submit")
    public String submit(Authentication auth,
                         @RequestParam Long submissionId,
                         @RequestParam String spiceName,
                         @RequestParam int rating,
                         @RequestParam(required = false) String comment,
                         @RequestParam(required = false) Integer freshness,
                         @RequestParam(required = false) Integer aroma,
                         @RequestParam(required = false) Integer packaging,
                         @RequestParam(required = false) Integer authenticity,
                         RedirectAttributes ra) {
        try {
            User customer = userRepository.findByEmail(auth.getName()).orElseThrow();
            reviewService.submit(customer, submissionId, rating, comment,
                    freshness, aroma, packaging, authenticity);
            ra.addFlashAttribute("reviewSuccess",
                    "Thanks! Your review helps other customers.");
        } catch (Exception e) {
            ra.addFlashAttribute("reviewError",
                    "Could not save review: " + e.getMessage());
        }
        String slug = URLEncoder.encode(spiceName, StandardCharsets.UTF_8);
        return "redirect:/shop/product/" + slug + "#reviews";
    }
}
