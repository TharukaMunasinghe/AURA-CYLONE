package com.auraceylon.auraceylon.repository;

import com.auraceylon.auraceylon.entity.ProductComplaint;
import com.auraceylon.auraceylon.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

public interface ProductComplaintRepository extends JpaRepository<ProductComplaint, Long> {

    long deleteByBatch_Id(Long batchId);

    @Modifying(flushAutomatically = true, clearAutomatically = false)
    @Transactional
    @Query("DELETE FROM ProductComplaint c WHERE c.batch.id = :batchId")
    int hardDeleteByBatchId(@Param("batchId") Long batchId);

    long deleteBySubmission_Id(Long submissionId);

    long deleteByCustomer_Id(Long customerId);

    List<ProductComplaint> findByCustomerOrderByCreatedAtDesc(User customer);

    List<ProductComplaint> findAllByOrderByCreatedAtDesc();

    List<ProductComplaint> findByStatusOrderByCreatedAtDesc(ProductComplaint.Status status);

    long countByStatus(ProductComplaint.Status status);

    long countByComplaintType(ProductComplaint.Type type);

    // Used for farmer issue reports (keep it lightweight: no fetch-joins needed)
    long countByBatch_Id(Long batchId);

    List<ProductComplaint> findByBatch_IdOrderByCreatedAtDesc(Long batchId, Pageable pageable);

    // Admin views render customer + (optional) batch/order links in Thymeleaf while
    // spring.jpa.open-in-view=false. Use fetch-joins to avoid LazyInitializationException.
    @Query("""
            SELECT c FROM ProductComplaint c
            JOIN FETCH c.customer cu
            LEFT JOIN FETCH c.relatedOrder o
            LEFT JOIN FETCH c.batch b
            LEFT JOIN FETCH c.submission s
            LEFT JOIN FETCH s.farmer f
            ORDER BY c.createdAt DESC
            """)
    List<ProductComplaint> findAllForAdmin();

    @Query("""
            SELECT c FROM ProductComplaint c
            JOIN FETCH c.customer cu
            LEFT JOIN FETCH c.relatedOrder o
            LEFT JOIN FETCH c.batch b
            LEFT JOIN FETCH c.submission s
            LEFT JOIN FETCH s.farmer f
            WHERE c.status = :status
            ORDER BY c.createdAt DESC
            """)
    List<ProductComplaint> findByStatusForAdmin(@Param("status") ProductComplaint.Status status);

    @Query("""
            SELECT c FROM ProductComplaint c
            JOIN FETCH c.customer cu
            LEFT JOIN FETCH c.relatedOrder o
            LEFT JOIN FETCH c.batch b
            LEFT JOIN FETCH c.submission s
            LEFT JOIN FETCH s.farmer f
            WHERE c.id = :id
            """)
    Optional<ProductComplaint> findByIdForAdmin(@Param("id") Long id);
}
