package com.auraceylon.auraceylon.repository;

import com.auraceylon.auraceylon.entity.FarmerProfile;
import com.auraceylon.auraceylon.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface FarmerProfileRepository extends JpaRepository<FarmerProfile, Long> {

    long deleteByUser_Id(Long userId);

    Optional<FarmerProfile> findByUser(User user);

    /** Prefer for trace pages — avoids any proxy edge cases from join-fetched {@link User}. */
    Optional<FarmerProfile> findByUser_Id(Long userId);

    boolean existsByUser(User user);
    List<FarmerProfile> findByIsApprovedFalseOrderByCreatedAtDesc();
    List<FarmerProfile> findAllByOrderByCreatedAtDesc();
}