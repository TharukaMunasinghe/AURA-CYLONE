package com.auraceylon.auraceylon.repository;

import com.auraceylon.auraceylon.entity.Order;
import com.auraceylon.auraceylon.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

public interface OrderRepository extends JpaRepository<Order, Long> {

    long deleteByCustomer_Id(Long customerId);

    @Modifying(flushAutomatically = true, clearAutomatically = false)
    @Transactional
    @Query("DELETE FROM Order o WHERE o.customer.id = :customerId")
    int hardDeleteByCustomerId(@Param("customerId") Long customerId);

    List<Order> findByCustomerOrderByCreatedAtDesc(User customer);

    List<Order> findAllByOrderByCreatedAtDesc();

    long countByStatus(Order.Status status);

    @Query("SELECT COALESCE(SUM(o.totalAmount), 0) FROM Order o WHERE o.status != 'CANCELLED'")
    BigDecimal totalRevenue();
}