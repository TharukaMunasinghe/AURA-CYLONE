package com.auraceylon.auraceylon.repository;

import com.auraceylon.auraceylon.entity.ProductReview;
import com.auraceylon.auraceylon.entity.ProductSubmission;
import com.auraceylon.auraceylon.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ProductReviewRepository extends JpaRepository<ProductReview, Long> {

    long deleteByCustomer_Id(Long customerId);

    long deleteBySubmission_Id(Long submissionId);

    List<ProductReview> findBySubmissionOrderByCreatedAtDesc(ProductSubmission submission);

    List<ProductReview> findBySubmission_SpiceNameIgnoreCaseOrderByCreatedAtDesc(String spiceName);

    Optional<ProductReview> findByCustomerAndSubmission(User customer, ProductSubmission submission);

    long countBySubmission_SpiceNameIgnoreCase(String spiceName);
}
