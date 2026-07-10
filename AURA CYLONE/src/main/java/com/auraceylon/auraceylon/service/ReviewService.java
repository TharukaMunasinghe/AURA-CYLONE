package com.auraceylon.auraceylon.service;

import com.auraceylon.auraceylon.entity.ProductReview;
import com.auraceylon.auraceylon.entity.ProductSubmission;
import com.auraceylon.auraceylon.entity.User;
import com.auraceylon.auraceylon.repository.ProductReviewRepository;
import com.auraceylon.auraceylon.repository.ProductSubmissionRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

/**
 * Customer rating & review service. Reviews are attached to a specific
 * ProductSubmission (one farmer's listing) but aggregated at the
 * canonical spice level on the shop/product pages.
 */
@Service
public class ReviewService {

    private final ProductReviewRepository reviewRepo;
    private final ProductSubmissionRepository submissionRepo;

    public ReviewService(ProductReviewRepository reviewRepo,
                         ProductSubmissionRepository submissionRepo) {
        this.reviewRepo = reviewRepo;
        this.submissionRepo = submissionRepo;
    }

    /** Upsert a review for (customer, submission). */
    public ProductReview submit(User customer, Long submissionId,
                                int rating, String comment,
                                Integer freshness, Integer aroma,
                                Integer packaging, Integer authenticity) {

        ProductSubmission sub = submissionRepo.findById(submissionId)
                .orElseThrow(() -> new IllegalArgumentException("Product not found"));

        ProductReview review = reviewRepo.findByCustomerAndSubmission(customer, sub)
                .orElseGet(ProductReview::new);

        review.setCustomer(customer);
        review.setSubmission(sub);
        review.setRating(clamp(rating, 1, 5));
        review.setComment(comment == null ? null : comment.trim());
        review.setFreshnessRating(clampNullable(freshness));
        review.setAromaRating(clampNullable(aroma));
        review.setPackagingRating(clampNullable(packaging));
        review.setAuthenticityRating(clampNullable(authenticity));

        return reviewRepo.save(review);
    }

    public List<ProductReview> forSpice(String spiceName) {
        if (spiceName == null) return List.of();
        return reviewRepo.findBySubmission_SpiceNameIgnoreCaseOrderByCreatedAtDesc(spiceName);
    }

    public List<ProductReview> forSubmission(ProductSubmission s) {
        return reviewRepo.findBySubmissionOrderByCreatedAtDesc(s);
    }

    public Optional<ProductReview> existing(User customer, Long submissionId) {
        return submissionRepo.findById(submissionId)
                .flatMap(s -> reviewRepo.findByCustomerAndSubmission(customer, s));
    }

    /** Average rating (1..5) for all submissions of the canonical spice name. */
    public double averageForSpice(String spiceName) {
        List<ProductReview> reviews = forSpice(spiceName);
        if (reviews.isEmpty()) return 0.0;
        double sum = reviews.stream()
                .mapToInt(r -> r.getRating() == null ? 0 : r.getRating())
                .sum();
        return sum / reviews.size();
    }

    public long countForSpice(String spiceName) {
        if (spiceName == null) return 0;
        return reviewRepo.countBySubmission_SpiceNameIgnoreCase(spiceName);
    }

    private int clamp(int v, int lo, int hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    private Integer clampNullable(Integer v) {
        if (v == null) return null;
        if (v < 1 || v > 5) return null;
        return v;
    }
}
