package com.auraceylon.auraceylon.repository;

import com.auraceylon.auraceylon.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);

    long countByRole(User.Role role);

    long countByIsActiveFalse();

    // ── NEW: find farmer by their unique QR code identifier ──
    Optional<User> findByFarmerCode(String farmerCode);

    // ── NEW: count verified farmers (for dashboard) ──
    long countByIsVerifiedTrue();

    // ── Admin notifications target ──
    List<User> findByRole(User.Role role);

    // ── Promo codes ──
    boolean existsByPromoCode(String promoCode);
    Optional<User> findByPromoCode(String promoCode);
}