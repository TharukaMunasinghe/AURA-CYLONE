package com.auraceylon.auraceylon.controller;

import com.auraceylon.auraceylon.entity.FarmerProfile;
import com.auraceylon.auraceylon.entity.ProductSubmission;
import com.auraceylon.auraceylon.entity.User;
import com.auraceylon.auraceylon.config.UploadPaths;
import com.auraceylon.auraceylon.repository.UserRepository;
import com.auraceylon.auraceylon.service.BatchService;
import com.auraceylon.auraceylon.service.FarmerService;
import com.auraceylon.auraceylon.service.ProductSubmissionQRService;
import com.auraceylon.auraceylon.service.ShopService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.file.*;
import java.time.LocalDate;
import java.util.UUID;

@Controller
@RequestMapping("/farmer")
public class FarmerController {

    @Autowired private FarmerService farmerService;
    @Autowired private UserRepository userRepository;
    @Autowired private BatchService batchService;
    @Autowired private ProductSubmissionQRService productSubmissionQRService;
    @Autowired private ShopService shopService;

    // ── Helper: get the currently logged-in user from Spring Security session ──
    private User getCurrentUser(Authentication auth) {
        return userRepository.findByEmail(auth.getName()).orElseThrow();
    }

    // ── Helper: saves an uploaded file to a subdirectory and returns its public URL ──
    // Returns null if no file was provided — callers must check before using
    private String saveFile(MultipartFile file, String subDir) throws IOException {
        if (file == null || file.isEmpty()) return null;

        // Create the directory if it doesn't exist yet
        Path dir = UploadPaths.staticUploadsRoot().resolve(subDir).normalize();
        Files.createDirectories(dir);

        // Use UUID prefix to avoid filename collisions from different farmers
        String safeBase = sanitizeUploadFilename(file.getOriginalFilename());
        String filename = UUID.randomUUID() + "_" + safeBase;
        Path target = dir.resolve(filename).normalize();
        if (!target.startsWith(dir)) {
            throw new IOException("Invalid upload path");
        }
        try (InputStream in = file.getInputStream()) {
            Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
        }

        // Return the web-accessible path (relative to /static/)
        return "/uploads/" + subDir + "/" + filename;
    }

    private static String sanitizeUploadFilename(String original) {
        if (original == null || original.isBlank()) return "upload.bin";
        Path leaf = Paths.get(original).getFileName();
        String name = (leaf != null ? leaf.toString() : original).trim();
        if (name.isBlank()) return "upload.bin";
        // Windows-friendly: strip characters that sometimes break multipart transfers / tooling
        name = name.replaceAll("[^a-zA-Z0-9._\\-]", "_");
        return name.isBlank() ? "upload.bin" : name;
    }

    // ── FARMER DASHBOARD ──
    // Shows different content depending on profile/approval state:
    // - No profile yet → show profile submission form
    // - Profile submitted but not approved → show pending message
    // - Approved → show product listings and submissions
    @GetMapping("/dashboard")
    public String dashboard(Authentication auth, Model model) {
        User user = getCurrentUser(auth);
        boolean hasProfile = farmerService.hasProfile(user);
        boolean isApproved = farmerService.isApproved(user);

        model.addAttribute("farmer", user);
        model.addAttribute("hasProfile", hasProfile);
        model.addAttribute("isApproved", isApproved);

        if (hasProfile) {
            model.addAttribute("profile", farmerService.getProfile(user).orElse(null));
        }

        if (isApproved) {
            // Show all submissions for this farmer (pending / rejected / approved)
            // so they can track everything they have submitted.
            var submissions = farmerService.getSubmissionsByFarmer(user).stream()
                    // Safety: hide legacy/test rows that don't map to the canonical spice catalogue
                    .filter(s -> shopService.canonicalize(s.getSpiceName()) != null)
                    .toList();
            model.addAttribute("submissions", submissions);
            // Map submission.id → Batch so the farmer can view/download each product's QR
            model.addAttribute("batchBySub", batchService.buildSubmissionBatchMap(submissions));
        }

        return "farmer/farmer-dashboard";
    }

    // ── SUBMIT / UPDATE FARMER PROFILE ──
    // Farmer fills in their details and uploads profile photo + certification
    // Admin then reviews and approves or rejects this profile
    @PostMapping("/profile/submit")
    public String submitProfile(
            Authentication auth,
            @RequestParam String phone,
            @RequestParam String region,
            @RequestParam String nic,
            @RequestParam(required = false) String farmName,
            @RequestParam(required = false) String bio,
            @RequestParam(required = false) Integer farmingSince,
            @RequestParam(required = false) String farmSizeAcres,
            @RequestParam(required = false) String specialitySpices,
            @RequestParam(value = "profileImage",  required = false) MultipartFile profileImage,
            @RequestParam(value = "certFile",       required = false) MultipartFile certFile,
            RedirectAttributes ra) {

        User user = getCurrentUser(auth);

        // If profile already exists, update it — otherwise create new
        FarmerProfile profile = farmerService.getProfile(user).orElse(new FarmerProfile());
        profile.setUser(user);
        profile.setPhone(phone);
        profile.setRegion(region);
        profile.setNic(nic);
        profile.setFarmName(farmName);
        profile.setBio(bio);
        profile.setFarmingSince(farmingSince);
        profile.setFarmSizeAcres(farmSizeAcres);
        profile.setSpecialitySpices(specialitySpices);

        try {
            // Save profile photo if uploaded
            String profileImgUrl = saveFile(profileImage, "farmer-photos");
            if (profileImgUrl != null) profile.setProfileImageUrl(profileImgUrl);

            // Save certification document if uploaded
            String certUrl = saveFile(certFile, "certifications");
            if (certUrl != null) profile.setCertificationUrl(certUrl);
        } catch (IOException ignored) {}

        // Don't reset approval status if already approved
        if (profile.getIsApproved() == null) profile.setIsApproved(false);
        farmerService.saveProfile(profile);

        ra.addFlashAttribute("success", "Profile submitted successfully. Awaiting admin approval.");
        return "redirect:/farmer/dashboard?submitted=true";
    }

    // ── SUBMIT PRODUCT SUPPLY ──
    // Farmer submits a spice they want to sell — includes document upload
    // Admin reviews before it appears in the shop
    @PostMapping("/product/submit")
    public String submitProduct(
            Authentication auth,
            @RequestParam String spiceName,
            @RequestParam String category,
            @RequestParam String description,
            @RequestParam BigDecimal quantityKg,
            @RequestParam BigDecimal pricePerKg,
            @RequestParam String harvestDate,
            @RequestParam String expiryDate,
            @RequestParam String region,
            @RequestParam(required = false) String uniqueBenefits,
            @RequestParam(value = "productImage",  required = false) MultipartFile productImage,
            @RequestParam(value = "harvestDoc",    required = false) MultipartFile harvestDoc,
            @RequestParam(value = "harvestDocName", required = false) String harvestDocName,
            RedirectAttributes ra) {

        User user = getCurrentUser(auth);

        // Block submission if farmer profile not yet approved by admin
        if (!farmerService.isApproved(user)) {
            return "redirect:/farmer/dashboard?error=notApproved";
        }

        // ── Validate harvest date ──
        // Must be a valid ISO date (yyyy-MM-dd), not in the future,
        // and within a reasonable range (browsers allow 5+ digit years otherwise).
        LocalDate parsedHarvestDate;
        try {
            parsedHarvestDate = LocalDate.parse(harvestDate);
        } catch (java.time.format.DateTimeParseException ex) {
            ra.addFlashAttribute("error",
                    "Invalid harvest date format. Please pick a valid date.");
            return "redirect:/farmer/dashboard";
        }
        LocalDate today = LocalDate.now();
        if (parsedHarvestDate.isAfter(today)) {
            ra.addFlashAttribute("error",
                    "Harvest date cannot be in the future.");
            return "redirect:/farmer/dashboard";
        }
        if (parsedHarvestDate.getYear() < 1990 || parsedHarvestDate.getYear() > today.getYear()) {
            ra.addFlashAttribute("error",
                    "Harvest year must be between 1990 and " + today.getYear() + ".");
            return "redirect:/farmer/dashboard";
        }

        // ── Validate expiry / best-before date ──
        // Required so customers always see a clear shelf life on the batch trace page.
        // Must parse, sit strictly after the harvest date, and be in the future.
        LocalDate parsedExpiryDate;
        try {
            parsedExpiryDate = LocalDate.parse(expiryDate);
        } catch (java.time.format.DateTimeParseException ex) {
            ra.addFlashAttribute("error",
                    "Invalid expiry date format. Please pick a valid date.");
            return "redirect:/farmer/dashboard";
        }
        if (!parsedExpiryDate.isAfter(parsedHarvestDate)) {
            ra.addFlashAttribute("error",
                    "Expiry date must be after the harvest date.");
            return "redirect:/farmer/dashboard";
        }
        if (!parsedExpiryDate.isAfter(today)) {
            ra.addFlashAttribute("error",
                    "Expiry date must be in the future.");
            return "redirect:/farmer/dashboard";
        }
        if (parsedExpiryDate.getYear() > today.getYear() + 10) {
            ra.addFlashAttribute("error",
                    "Expiry date looks too far in the future — please double-check.");
            return "redirect:/farmer/dashboard";
        }

        ProductSubmission submission = new ProductSubmission();
        submission.setFarmer(user);
        submission.setSpiceName(spiceName);
        submission.setCategory(category);
        submission.setDescription(description);
        submission.setQuantityKg(quantityKg);
        submission.setPricePerKg(pricePerKg);
        submission.setHarvestDate(parsedHarvestDate);
        submission.setExpiryDate(parsedExpiryDate);
        submission.setRegion(region);
        submission.setUniqueBenefits(uniqueBenefits);

        // New submissions always start as PENDING — admin must approve
        submission.setStatus(ProductSubmission.Status.PENDING);

        try {
            // ── Save product image (OPTIONAL) ──
            // If the farmer uploads a photo we use it. Otherwise productImageUrl
            // stays null and ShopService auto-resolves it to the canonical local
            // image /images/spices/<slug>.jpg for the selected spice — farmers
            // no longer have to hunt for a stock photo of their own spice.
            String imgUrl = saveFile(productImage, "product-images");
            if (imgUrl != null) {
                submission.setProductImageUrl(imgUrl);
            }

            // Optional harvest/lab document
            String docUrl = saveFile(harvestDoc, "harvest-docs");
            if (docUrl != null) {
                submission.setHarvestDocUrl(docUrl);
                submission.setHarvestDocName(
                        harvestDocName != null && !harvestDocName.isBlank()
                                ? harvestDocName
                                : harvestDoc.getOriginalFilename()
                );
            }
        } catch (IOException ex) {
            ra.addFlashAttribute("error",
                    "Could not save uploaded file: " + ex.getMessage());
            return "redirect:/farmer/dashboard";
        }

        farmerService.saveSubmission(submission);
        // Generate a unique per-product QR immediately on submission
        // (embeds farmer + submission details in the QR payload)
        productSubmissionQRService.ensureQrFor(submission);

        ra.addFlashAttribute("success", "Product submitted for review. You will be notified once approved.");
        return "redirect:/farmer/dashboard?productSubmitted=true";
    }

    // ── UPDATE PRODUCT IMAGE ──
    // Lets a farmer replace / add the photo for an existing submission without
    // having to delete and re-create it. Useful when an earlier submission
    // went through without a photo attached.
    @PostMapping("/product/{id}/update-image")
    public String updateProductImage(@PathVariable Long id,
                                     Authentication auth,
                                     @RequestParam("productImage") MultipartFile productImage,
                                     RedirectAttributes ra) {
        User user = getCurrentUser(auth);

        farmerService.getSubmissionById(id).ifPresent(sub -> {
            // Security: make sure this submission belongs to the logged-in farmer
            if (!sub.getFarmer().getId().equals(user.getId())) return;

            try {
                String imgUrl = saveFile(productImage, "product-images");
                if (imgUrl == null) {
                    ra.addFlashAttribute("error",
                            "No image selected. Please attach a product photo.");
                    return;
                }
                sub.setProductImageUrl(imgUrl);
                farmerService.saveSubmission(sub);
                ra.addFlashAttribute("success", "Product image updated.");
            } catch (IOException ex) {
                ra.addFlashAttribute("error",
                        "Could not save image: " + ex.getMessage());
            }
        });

        return "redirect:/farmer/dashboard";
    }

    // ── TOGGLE OUT OF STOCK ──
    // Farmer can pause/resume a listing without deleting it
    // When out of stock, the product is hidden from the shop but record is kept
    @PostMapping("/product/toggle-stock/{id}")
    public String toggleStock(@PathVariable Long id,
                              Authentication auth,
                              RedirectAttributes ra) {
        User user = getCurrentUser(auth);

        // Find the submission and verify it belongs to this farmer (security check)
        farmerService.getSubmissionById(id).ifPresent(sub -> {
            if (sub.getFarmer().getId().equals(user.getId())) {
                // Flip the out-of-stock flag
                boolean currentState = sub.getIsOutOfStock() != null && sub.getIsOutOfStock();
                sub.setIsOutOfStock(!currentState);
                farmerService.saveSubmission(sub);
            }
        });

        ra.addFlashAttribute("success", "Stock status updated.");
        return "redirect:/farmer/dashboard";
    }

    // ── EARNINGS PAGE ──
    // Shows the farmer their total earnings with the commission breakdown:
    // Supply Value → 15% commission to platform → 85% payable to farmer
    @GetMapping("/earnings")
    public String earnings(Authentication auth, Model model) {
        User user = getCurrentUser(auth);

        if (!farmerService.isApproved(user)) return "redirect:/farmer/dashboard";

        model.addAttribute("earnings", farmerService.getFarmerEarnings(user));

        // Only show approved submissions on earnings page
        model.addAttribute("submissions", farmerService.getSubmissionsByFarmer(user)
                .stream()
                .filter(s -> s.getStatus().name().equals("APPROVED"))
                .toList());

        // Commission rate constant for display in the template
        model.addAttribute("commissionRate", 15);

        return "farmer/earnings";
    }
}