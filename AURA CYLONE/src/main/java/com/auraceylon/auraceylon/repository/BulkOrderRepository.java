package com.auraceylon.auraceylon.repository;

import com.auraceylon.auraceylon.entity.BulkOrder;
import com.auraceylon.auraceylon.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface BulkOrderRepository extends JpaRepository<BulkOrder, Long> {

    long deleteByBuyer_Id(Long buyerId);

    List<BulkOrder> findByBuyerOrderByCreatedAtDesc(User buyer);

    List<BulkOrder> findAllByOrderByCreatedAtDesc();

    List<BulkOrder> findByStatusOrderByCreatedAtDesc(BulkOrder.Status status);

    long countByStatus(BulkOrder.Status status);

    long countByBuyer(User buyer);
}
