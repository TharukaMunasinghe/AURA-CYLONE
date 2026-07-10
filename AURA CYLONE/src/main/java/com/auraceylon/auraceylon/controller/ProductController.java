package com.auraceylon.auraceylon.controller;

import com.auraceylon.auraceylon.entity.Product;
import com.auraceylon.auraceylon.entity.ProductSubmission;
import com.auraceylon.auraceylon.repository.ProductSubmissionRepository;
import com.auraceylon.auraceylon.service.ProductService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.Map;

@Controller
@RequestMapping("/admin/products")
public class ProductController {

    @Autowired
    private ProductService productService;
    @Autowired private ProductSubmissionRepository submissionRepository;

    // ── LIST ALL PRODUCTS ──
    @GetMapping
    public String listProducts(Model model) {
        model.addAttribute("products", productService.getAllProducts());
        // Chart data: which farmers supply which products (based on APPROVED submissions)
        var spiceRows = submissionRepository.countDistinctFarmersBySpice(ProductSubmission.Status.APPROVED);
        var farmerRows = submissionRepository.countApprovedSubmissionsByFarmerName(ProductSubmission.Status.APPROVED);
        var categoryRows = submissionRepository.sumQuantityKgByCategory(ProductSubmission.Status.APPROVED);
        var totalQtyKg = submissionRepository.totalQuantityKgByStatus(ProductSubmission.Status.APPROVED);

        java.util.List<String> spiceLabels = spiceRows.stream().map(r -> (String) r[0]).toList();
        java.util.List<Long> spiceCounts   = spiceRows.stream()
                .map(r -> ((Number) r[1]).longValue())
                .toList();
        java.util.List<String> farmerLabels = farmerRows.stream().map(r -> (String) r[0]).toList();
        java.util.List<Long> farmerCounts   = farmerRows.stream()
                .map(r -> ((Number) r[1]).longValue())
                .toList();

        java.util.List<String> categoryLabels = categoryRows.stream()
                .map(r -> r[0] == null ? "Uncategorized" : r[0].toString())
                .toList();
        java.util.List<java.math.BigDecimal> categoryTotals = categoryRows.stream()
                .map(r -> (java.math.BigDecimal) r[1])
                .toList();

        // Pass as real collections so Thymeleaf inline JS can emit valid arrays.
        model.addAttribute("spiceLabels",  spiceLabels);
        model.addAttribute("spiceCounts",  spiceCounts);
        model.addAttribute("farmerLabels", farmerLabels);
        model.addAttribute("farmerCounts", farmerCounts);
        model.addAttribute("categoryLabels", categoryLabels);
        model.addAttribute("categoryTotals", categoryTotals);
        model.addAttribute("totalAvailableKg", totalQtyKg);
        return "admin/products";
    }

    // ── ADD NEW PRODUCT ──
    @PostMapping("/add")
    public String addProduct(
            @RequestParam String name,
            @RequestParam String description,
            @RequestParam String category,
            @RequestParam BigDecimal pricePerKg,
            @RequestParam BigDecimal stockKg,
            @RequestParam(required = false) String imageUrl) {

        Product p = new Product();
        p.setName(name);
        p.setDescription(description);
        p.setCategory(category);
        p.setPricePerKg(pricePerKg);
        p.setStockKg(stockKg);
        p.setImageUrl(imageUrl != null && !imageUrl.isBlank() ? imageUrl : null);
        p.setIsActive(true);
        productService.save(p);

        return "redirect:/admin/products?success=true";
    }

    // ── DELETE PRODUCT ──
    @DeleteMapping("/{id}")
    @ResponseBody
    public ResponseEntity<?> deleteProduct(@PathVariable Long id) {
        productService.deleteProduct(id);
        return ResponseEntity.ok(Map.of("success", true));
    }

    // ── TOGGLE ACTIVE ──
    @PostMapping("/{id}/toggle")
    @ResponseBody
    public ResponseEntity<?> toggleProduct(
            @PathVariable Long id,
            @RequestBody Map<String, Boolean> body) {
        boolean active = body.getOrDefault("active", true);
        productService.toggleActive(id, active);
        return ResponseEntity.ok(Map.of("success", true));
    }
}