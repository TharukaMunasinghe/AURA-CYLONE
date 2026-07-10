package com.auraceylon.auraceylon.repository;

import com.auraceylon.auraceylon.entity.Advertisement;
import com.auraceylon.auraceylon.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Repository
public interface AdvertisementRepository extends JpaRepository<Advertisement, Long> {

    long deleteByUser_Id(Long userId);

    List<Advertisement> findByUserOrderByCreatedAtDesc(User user);

    List<Advertisement> findAllByOrderByCreatedAtDesc();

    List<Advertisement> findByStatusOrderByCreatedAtDesc(Advertisement.Status status);

    // ── Active ads for shop pop-up ──
    // Uses enum parameter instead of string to avoid mismatch
    @Query("SELECT a FROM Advertisement a WHERE a.status = :status " +
            "AND a.startDate <= :today AND a.endDate >= :today")
    List<Advertisement> findActiveAds(
            @Param("status") Advertisement.Status status,
            @Param("today") LocalDate today);

    long countByStatus(Advertisement.Status status);

    @Query("SELECT COALESCE(SUM(a.feePaid), 0) FROM Advertisement a " +
            "WHERE a.status != 'PENDING'")
    BigDecimal totalAdRevenue();
}