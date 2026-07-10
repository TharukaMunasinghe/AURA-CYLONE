package com.auraceylon.auraceylon.repository;

import com.auraceylon.auraceylon.entity.Membership;
import com.auraceylon.auraceylon.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface MembershipRepository extends JpaRepository<Membership, Long> {

    long deleteByUser_Id(Long userId);

    Optional<Membership> findByUser(User user);
    boolean existsByUserAndStatus(User user, Membership.Status status);
    List<Membership> findAllByOrderByStartedAtDesc();
    long countByStatus(Membership.Status status);
}