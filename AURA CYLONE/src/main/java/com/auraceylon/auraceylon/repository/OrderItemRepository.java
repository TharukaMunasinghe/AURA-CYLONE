package com.auraceylon.auraceylon.repository;

import com.auraceylon.auraceylon.entity.OrderItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public interface OrderItemRepository extends JpaRepository<OrderItem, Long> {

    long deleteByBatch_Id(Long batchId);

    @Modifying(flushAutomatically = true, clearAutomatically = false)
    @Transactional
    @Query("DELETE FROM OrderItem oi WHERE oi.batch.id = :batchId")
    int hardDeleteByBatchId(@Param("batchId") Long batchId);

    @Modifying(flushAutomatically = true, clearAutomatically = false)
    @Transactional
    @Query("DELETE FROM OrderItem oi WHERE oi.order.customer.id = :customerId")
    int hardDeleteByCustomerId(@Param("customerId") Long customerId);
}
