package com.auraceylon.auraceylon.controller;

import com.auraceylon.auraceylon.entity.Batch;
import com.auraceylon.auraceylon.entity.ProductReview;
import com.auraceylon.auraceylon.entity.ProductSubmission;
import com.auraceylon.auraceylon.entity.User;
import com.auraceylon.auraceylon.repository.BatchRepository;
import com.auraceylon.auraceylon.repository.UserRepository;
import com.auraceylon.auraceylon.service.AdvertisementService;
import com.auraceylon.auraceylon.service.BatchService;
import com.auraceylon.auraceylon.service.RecallNoticeService;
import com.auraceylon.auraceylon.service.ReviewService;
import com.auraceylon.auraceylon.service.ShopService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Controller
public class ShopController {

    @Autowired private ShopService shopService;
    @Autowired private BatchRepository batchRepository;
    @Autowired private BatchService batchService;
    @Autowired private RecallNoticeService recallNoticeService;
    @Autowired private AdvertisementService adService;
    @Autowired private ReviewService reviewService;
    @Autowired private UserRepository userRepository;

    // ── SHOP GRID ──
    // Passes active ads for the Featured Farmer Spotlight pop-up
    @GetMapping("/shop")
    public String shopPage(
            @RequestParam(required = false, defaultValue = "All") String category,
            @RequestParam(required = false) String search,
            Model model) {

        List<Map<String, Object>> grid = shopService.getShopGrid(category);

        if (search != null && !search.isBlank()) {
            String q = search.toLowerCase();
            grid = grid.stream()
                    .filter(c -> c.get("spiceName").toString().toLowerCase().contains(q))
                    .toList();
        }

        model.addAttribute("products",       grid);
        model.addAttribute("categories",     shopService.getCategories());
        model.addAttribute("activeCategory", category);
        model.addAttribute("search",         search);
        // Active ads shown as Featured Farmer Spotlight pop-up in shop
        model.addAttribute("activeAds",      adService.getActiveAds());
        return "customer/product-listing";
    }

    // ── PRODUCT DETAIL ──
    @GetMapping("/shop/product/{spiceName}")
    public String productDetail(@PathVariable String spiceName,
                                @AuthenticationPrincipal User user,
                                Model model) {

        // Canonicalize the URL param so /shop/product/Pepper, /shop/product/Black%20Pepper
        // and /shop/product/pepper all resolve to the same canonical spice.
        String canonical = shopService.getCanonicalName(spiceName);

        List<ProductSubmission> listings = shopService.getListingsForSpice(canonical);
        if (listings.isEmpty()) return "redirect:/shop";

        // Aggregate all published batches for every raw DB name that bucketed
        // into this canonical spice (e.g. "Black Pepper" + "Pepper" both feed
        // the "Pepper" card).
        List<String> rawNames = listings.stream()
                .map(ProductSubmission::getSpiceName)
                .filter(n -> n != null && !n.isBlank())
                .distinct()
                .toList();

        List<Batch> batches = new java.util.ArrayList<>();
        for (String name : rawNames) {
            batches.addAll(batchRepository.findBySubmission_SpiceNameAndIsPublishedTrue(name));
        }
        // Fix/normalize older batches that had incorrect pack pricing
        for (int i = 0; i < batches.size(); i++) {
            batches.set(i, batchService.ensurePackPricesUpToDate(batches.get(i)));
        }

        // Active issue notice per batch (used to flag + block purchase in shop UI)
        java.util.Map<Long, com.auraceylon.auraceylon.entity.RecallNotice> activeRecallByBatchId = new java.util.HashMap<>();
        for (Batch b : batches) {
            recallNoticeService.activeForBatch(b).ifPresent(n -> activeRecallByBatchId.put(b.getId(), n));
        }

        // ── Customer reviews & ratings ──
        List<ProductReview> reviews = reviewService.forSpice(canonical);
        double customerAverage   = reviewService.averageForSpice(canonical);
        long   customerReviewCnt = reviewService.countForSpice(canonical);

        // Has the logged-in customer already reviewed this spice?
        ProductReview existingReview = null;
        if (user != null) {
            User customer = userRepository.findByEmail(user.getEmail()).orElse(null);
            if (customer != null && !listings.isEmpty()) {
                for (ProductSubmission s : listings) {
                    var r = reviewService.existing(customer, s.getId());
                    if (r.isPresent()) { existingReview = r.get(); break; }
                }
            }
        }

        model.addAttribute("spiceName",   canonical);
        model.addAttribute("sinhalaName", shopService.getSinhalaName(canonical));
        model.addAttribute("listings",    listings);
        model.addAttribute("batches",     batches);
        model.addAttribute("activeRecallByBatchId", activeRecallByBatchId);
        model.addAttribute("imageUrl",    shopService.getImageForSpice(canonical));
        model.addAttribute("rating",      shopService.getRatingForSpice(canonical));
        model.addAttribute("reviewCount", shopService.getReviewCountForSpice(canonical));
        model.addAttribute("category",    listings.get(0).getCategory());
        model.addAttribute("loggedIn",    user != null);

        model.addAttribute("reviews",             reviews);
        model.addAttribute("customerAverage",     customerAverage);
        model.addAttribute("customerReviewCount", customerReviewCnt);
        model.addAttribute("existingReview",      existingReview);
        model.addAttribute("reviewSubmissionId",
                listings.isEmpty() ? null : listings.get(0).getId());
        return "customer/product-detail";
    }
}