package com.auraceylon.auraceylon.service;

import com.auraceylon.auraceylon.dto.FarmerPaymentSummary;
import com.auraceylon.auraceylon.entity.*;
import com.auraceylon.auraceylon.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class FarmerService {

    @Autowired private FarmerProfileRepository farmerProfileRepository;
    @Autowired private ProductSubmissionRepository productSubmissionRepository;
    @Autowired private ProductRepository productRepository;
    @Autowired private BatchRepository batchRepository;
    @Autowired private BatchService batchService;
    @Autowired private NotificationService notificationService;

    // ── FARMER PROFILE ──────────────────────────────────────────────────

    // Check if farmer has submitted their profile yet
    public boolean hasProfile(User user) {
        return farmerProfileRepository.existsByUser(user);
    }

    // Get farmer's full profile details
    public Optional<FarmerProfile> getProfile(User user) {
        return farmerProfileRepository.findByUser(user);
    }

    // ── Get farmer profile by its own ID (used by admin verify/revoke) ──
    public Optional<FarmerProfile> getProfileById(Long profileId) {
        return farmerProfileRepository.findById(profileId);
    }

    // Save or update a farmer profile
    public FarmerProfile saveProfile(FarmerProfile profile) {
        return farmerProfileRepository.save(profile);
    }

    // Check if admin has approved this farmer's profile
    public boolean isApproved(User user) {
        return farmerProfileRepository.findByUser(user)
                .map(FarmerProfile::getIsApproved)
                .orElse(false);
    }

    // ── ADMIN: ALL FARMERS ───────────────────────────────────────────────

    // Get all farmer profiles ordered by newest first
    public List<FarmerProfile> getAllFarmerProfiles() {
        return farmerProfileRepository.findAllByOrderByCreatedAtDesc();
    }

    // Get only farmers awaiting approval
    public List<FarmerProfile> getPendingFarmerProfiles() {
        return farmerProfileRepository.findByIsApprovedFalseOrderByCreatedAtDesc();
    }

    // Admin approves a farmer profile — they can now submit products
    public void approveFarmer(Long profileId) {
        farmerProfileRepository.findById(profileId).ifPresent(p -> {
            p.setIsApproved(true);
            farmerProfileRepository.save(p);
            notificationService.success(p.getUser(),
                    "Farmer profile approved",
                    "Your farmer profile has been approved by the Aura Ceylon team. "
                            + "You can now submit products for listing.",
                    "/farmer/dashboard");
        });
    }

    // Admin rejects a farmer profile
    public void rejectFarmer(Long profileId) {
        farmerProfileRepository.findById(profileId).ifPresent(p -> {
            p.setIsApproved(false);
            farmerProfileRepository.save(p);
            notificationService.warning(p.getUser(),
                    "Farmer profile not approved",
                    "Your farmer profile was not approved. Please review your details "
                            + "and resubmit, or contact admin support for guidance.",
                    "/farmer/dashboard");
        });
    }

    // ── PRODUCT SUBMISSIONS ──────────────────────────────────────────────

    // Save a new or updated product submission
    public ProductSubmission saveSubmission(ProductSubmission submission) {
        return productSubmissionRepository.save(submission);
    }

    // Get all submissions by a specific farmer (for their dashboard)
    public List<ProductSubmission> getSubmissionsByFarmer(User farmer) {
        return productSubmissionRepository.findByFarmerOrderByCreatedAtDesc(farmer);
    }

    // ── NEW: Get a single submission by ID (used for out-of-stock toggle) ──
    public Optional<ProductSubmission> getSubmissionById(Long id) {
        return productSubmissionRepository.findById(id);
    }

    // Get all submissions currently awaiting admin review
    public List<ProductSubmission> getPendingSubmissions() {
        return productSubmissionRepository.findByStatusOrderByCreatedAtDesc(
                ProductSubmission.Status.PENDING);
    }

    // Get all submissions regardless of status (for admin overview)
    public List<ProductSubmission> getAllSubmissions() {
        return productSubmissionRepository.findAllByOrderByCreatedAtDesc();
    }

    // ── ADMIN: APPROVE SUBMISSION → AUTO-CREATE BATCH + QR ──
    // When admin approves a farmer submission:
    //   1. Marks submission as APPROVED
    //   2. Auto-creates a Product entry in the catalogue
    //   3. Auto-creates a published Batch with a QR code for traceability
    //   4. Admin can override the farmer's requested price with a final selling price
    //
    // All steps run in one transaction so a batch/QR failure does not leave an
    // "approved" submission without a batch (the old try/catch only logged to stderr).
    // If a row is already APPROVED but has no batch (legacy bad data), approving again
    // only creates the missing batch and product catalogue row is skipped.
    @Transactional(rollbackFor = Exception.class)
    public void approveSubmission(Long submissionId, BigDecimal finalPrice) {
        ProductSubmission sub = productSubmissionRepository.findById(submissionId)
                .orElseThrow(() -> new IllegalArgumentException("Submission not found"));

        boolean hasBatch = batchRepository.findFirstBySubmission_IdOrderByCreatedAtDesc(submissionId).isPresent();
        if (sub.getStatus() == ProductSubmission.Status.APPROVED && hasBatch) {
            return;
        }

        boolean repairMissingBatch =
                sub.getStatus() == ProductSubmission.Status.APPROVED && !hasBatch;

        if (!repairMissingBatch && sub.getStatus() != ProductSubmission.Status.PENDING) {
            throw new IllegalStateException(
                    "Only pending submissions can be approved (current status: " + sub.getStatus() + ").");
        }

        BigDecimal sellingPrice = resolveSellingPriceForApproval(finalPrice, sub.getPricePerKg());
        if (sub.getQuantityKg() == null || sub.getQuantityKg().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException(
                    "Farmer submission is missing a valid quantity (kg); fix the submission before approving.");
        }

        if (!repairMissingBatch) {
            sub.setStatus(ProductSubmission.Status.APPROVED);
            productSubmissionRepository.save(sub);

            Product product = new Product();
            product.setName(sub.getSpiceName());
            product.setCategory(sub.getCategory());
            product.setDescription(sub.getDescription());
            product.setPricePerKg(sellingPrice);
            product.setStockKg(sub.getQuantityKg());
            product.setIsActive(true);
            productRepository.save(product);
        }

        batchService.createBatch(
                submissionId,
                new BigDecimal("500.00"),
                new BigDecimal("300.00"),
                sellingPrice,
                40, 40, 20,
                "Pending lab verification",
                repairMissingBatch
                        ? "Auto-created on admin approval (batch repair)"
                        : "Auto-created on admin approval");

        if (!repairMissingBatch) {
            notificationService.success(sub.getFarmer(),
                    "Product approved: " + sub.getSpiceName(),
                    "Your " + sub.getSpiceName() + " submission has been approved and is now live in the shop. "
                            + "A traceable batch with a QR code has been created automatically.",
                    "/farmer/dashboard");
        }
    }

    private static BigDecimal resolveSellingPriceForApproval(BigDecimal finalPrice, BigDecimal farmerPricePerKg) {
        if (finalPrice != null && finalPrice.compareTo(BigDecimal.ZERO) > 0) {
            return finalPrice;
        }
        if (farmerPricePerKg != null && farmerPricePerKg.compareTo(BigDecimal.ZERO) > 0) {
            return farmerPricePerKg;
        }
        throw new IllegalArgumentException(
                "Set a final selling price per kg on approval, or ensure the farmer entered a valid price/kg.");
    }

    // Admin rejects a submission with a reason the farmer can see
    public void rejectSubmission(Long submissionId, String notes) {
        productSubmissionRepository.findById(submissionId).ifPresent(sub -> {
            sub.setStatus(ProductSubmission.Status.REJECTED);
            // Store the reason so farmer knows what to fix and resubmit
            sub.setAdminNotes(notes);
            productSubmissionRepository.save(sub);

            String reason = (notes == null || notes.isBlank())
                    ? "Please review your submission and try again."
                    : notes;
            notificationService.warning(sub.getFarmer(),
                    "Product not approved: " + sub.getSpiceName(),
                    "Your " + sub.getSpiceName() + " submission was not approved. Reason: " + reason,
                    "/farmer/dashboard");
        });
    }

    // ── PAYMENT SUMMARIES (Admin view) ───────────────────────────────────
    // Groups all approved submissions by farmer and calculates what each is owed
    public List<FarmerPaymentSummary> getAllFarmerPaymentSummaries() {
        List<ProductSubmission> approved = productSubmissionRepository
                .findByStatusOrderByCreatedAtDesc(ProductSubmission.Status.APPROVED);

        // Group submissions by farmer ID
        Map<Long, List<ProductSubmission>> byFarmer = approved.stream()
                .collect(Collectors.groupingBy(s -> s.getFarmer().getId()));

        List<FarmerPaymentSummary> summaries = new ArrayList<>();
        for (Map.Entry<Long, List<ProductSubmission>> entry : byFarmer.entrySet()) {
            List<ProductSubmission> subs = entry.getValue();
            User farmer = subs.get(0).getFarmer();

            // Total supply value = sum of (price × quantity) for all approved submissions
            BigDecimal total = subs.stream()
                    .map(s -> {
                        BigDecimal p = s.getPricePerKg() != null ? s.getPricePerKg() : BigDecimal.ZERO;
                        BigDecimal q = s.getQuantityKg() != null ? s.getQuantityKg() : BigDecimal.ZERO;
                        return p.multiply(q);
                    })
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            String region = farmerProfileRepository.findByUser(farmer)
                    .map(FarmerProfile::getRegion).orElse("—");

            summaries.add(new FarmerPaymentSummary(
                    farmer.getId(), farmer.getFullName(), farmer.getEmail(),
                    region, subs.size(), total, false
            ));
        }
        return summaries;
    }

    // ── FARMER EARNINGS (Farmer's own view) ──────────────────────────────
    // Shows a single farmer their own earnings summary
    public FarmerPaymentSummary getFarmerEarnings(User farmer) {
        List<ProductSubmission> approved = productSubmissionRepository
                .findByStatusOrderByCreatedAtDesc(ProductSubmission.Status.APPROVED)
                .stream()
                .filter(s -> s.getFarmer().getId().equals(farmer.getId()))
                .collect(Collectors.toList());

        // Total supply value for this farmer
        BigDecimal total = approved.stream()
                .map(s -> {
                    BigDecimal p = s.getPricePerKg() != null ? s.getPricePerKg() : BigDecimal.ZERO;
                    BigDecimal q = s.getQuantityKg() != null ? s.getQuantityKg() : BigDecimal.ZERO;
                    return p.multiply(q);
                })
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        String region = farmerProfileRepository.findByUser(farmer)
                .map(FarmerProfile::getRegion).orElse("—");

        return new FarmerPaymentSummary(
                farmer.getId(), farmer.getFullName(), farmer.getEmail(),
                region, approved.size(), total, false
        );
    }
}