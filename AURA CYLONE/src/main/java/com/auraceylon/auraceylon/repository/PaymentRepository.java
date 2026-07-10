package com.auraceylon.auraceylon.repository;

import com.auraceylon.auraceylon.entity.Payment;
import com.auraceylon.auraceylon.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

    long deleteByUser_Id(Long userId);

    List<Payment> findByUserOrderByCreatedAtDesc(User user);

    Optional<Payment> findByTransactionId(String transactionId);

    List<Payment> findByOrderId(Long orderId);

    @Query("SELECT COALESCE(SUM(p.amount), 0) FROM Payment p WHERE p.status = 'SUCCESS' AND p.type = 'ORDER'")
    BigDecimal totalOrderPayments();
}