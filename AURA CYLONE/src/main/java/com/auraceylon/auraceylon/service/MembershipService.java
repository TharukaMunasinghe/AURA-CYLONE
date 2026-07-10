package com.auraceylon.auraceylon.service;

import com.auraceylon.auraceylon.entity.Membership;
import com.auraceylon.auraceylon.entity.User;
import com.auraceylon.auraceylon.repository.MembershipRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class MembershipService {

    @Autowired
    private MembershipRepository membershipRepository;

    // Plan pricing
    public static final BigDecimal MONTHLY_PRICE = new BigDecimal("1499.00");
    public static final BigDecimal ANNUAL_PRICE  = new BigDecimal("12999.00");

    public boolean isPremium(User user) {
        return membershipRepository.existsByUserAndStatus(user, Membership.Status.ACTIVE);
    }

    public Optional<Membership> getMembership(User user) {
        return membershipRepository.findByUser(user);
    }

    // Called after fake payment succeeds
    public Membership activate(User user, Membership.Plan plan) {
        // If existing membership, update it
        Membership membership = membershipRepository.findByUser(user)
                .orElse(new Membership());

        membership.setUser(user);
        membership.setPlan(plan);
        membership.setStatus(Membership.Status.ACTIVE);
        membership.setAmountPaid(plan == Membership.Plan.MONTHLY ? MONTHLY_PRICE : ANNUAL_PRICE);
        membership.setTransactionId("TXN-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        membership.setStartedAt(LocalDateTime.now());
        membership.setExpiresAt(plan == Membership.Plan.MONTHLY
                ? LocalDateTime.now().plusMonths(1)
                : LocalDateTime.now().plusYears(1));

        return membershipRepository.save(membership);
    }

    public void cancel(User user) {
        membershipRepository.findByUser(user).ifPresent(m -> {
            m.setStatus(Membership.Status.CANCELLED);
            membershipRepository.save(m);
        });
    }

    // Admin
    public List<Membership> getAllMemberships() {
        return membershipRepository.findAllByOrderByStartedAtDesc();
    }

    public long countActive() {
        return membershipRepository.countByStatus(Membership.Status.ACTIVE);
    }

    public BigDecimal totalRevenue() {
        return membershipRepository.findAllByOrderByStartedAtDesc().stream()
                .map(Membership::getAmountPaid)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}