package com.auraceylon.auraceylon.repository;

import com.auraceylon.auraceylon.entity.ProductSubmission;
import com.auraceylon.auraceylon.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

@Repository
public interface ProductSubmissionRepository extends JpaRepository<ProductSubmission, Long> {

    List<ProductSubmission> findByFarmerOrderByCreatedAtDesc(User farmer);

    List<ProductSubmission> findByStatusOrderByCreatedAtDesc(ProductSubmission.Status status);

    List<ProductSubmission> findAllByOrderByCreatedAtDesc();

    // Shop: all farmers selling a specific spice, sorted cheapest first
    List<ProductSubmission> findBySpiceNameAndStatusOrderByPricePerKgAsc(
            String spiceName, ProductSubmission.Status status);

    // Shop grid (canonical bucketing): every approved submission, cheapest first
    List<ProductSubmission> findByStatusOrderByPricePerKgAsc(ProductSubmission.Status status);

    // Shop grid: distinct approved spice names
    @Query("SELECT DISTINCT s.spiceName FROM ProductSubmission s WHERE s.status = 'APPROVED' ORDER BY s.spiceName ASC")
    List<String> findDistinctApprovedSpiceNames();

    // ── NEW: farmer's approved products for public profile page ──
    List<ProductSubmission> findByFarmerAndStatusOrderByCreatedAtDesc(
            User farmer, ProductSubmission.Status status);

    // ── NEW: count all approved submissions (for dashboard) ──
    long countByStatus(ProductSubmission.Status status);

    // ── NEW: trace a farmer submission by its unique code (SUB-YYYY-NNNNNN) ──
    Optional<ProductSubmission> findByTraceCode(String traceCode);

    @Query("""
            SELECT DISTINCT s FROM ProductSubmission s
            LEFT JOIN FETCH s.farmer f
            WHERE s.id = :id
            """)
    Optional<ProductSubmission> findByIdWithFarmer(@Param("id") Long id);

    // ── Admin analytics: products ↔ farmers ──
    @Query("""
            SELECT s.spiceName, COUNT(DISTINCT s.farmer.id)
            FROM ProductSubmission s
            WHERE s.status = :status
            GROUP BY s.spiceName
            ORDER BY COUNT(DISTINCT s.farmer.id) DESC, s.spiceName ASC
            """)
    List<Object[]> countDistinctFarmersBySpice(@Param("status") ProductSubmission.Status status);

    @Query("""
            SELECT f.fullName, COUNT(s.id)
            FROM ProductSubmission s
            JOIN s.farmer f
            WHERE s.status = :status
            GROUP BY f.fullName
            ORDER BY COUNT(s.id) DESC, f.fullName ASC
            """)
    List<Object[]> countApprovedSubmissionsByFarmerName(@Param("status") ProductSubmission.Status status);

    @Query("""
            SELECT COALESCE(SUM(s.quantityKg), 0)
            FROM ProductSubmission s
            WHERE s.status = :status
            """)
    java.math.BigDecimal totalQuantityKgByStatus(@Param("status") ProductSubmission.Status status);

    @Query("""
            SELECT s.category, COALESCE(SUM(s.quantityKg), 0)
            FROM ProductSubmission s
            WHERE s.status = :status
            GROUP BY s.category
            ORDER BY COALESCE(SUM(s.quantityKg), 0) DESC
            """)
    List<Object[]> sumQuantityKgByCategory(@Param("status") ProductSubmission.Status status);
}