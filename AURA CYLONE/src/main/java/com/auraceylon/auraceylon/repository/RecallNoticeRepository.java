package com.auraceylon.auraceylon.repository;

import com.auraceylon.auraceylon.entity.Batch;
import com.auraceylon.auraceylon.entity.RecallNotice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

public interface RecallNoticeRepository extends JpaRepository<RecallNotice, Long> {

    long deleteByBatch_Id(Long batchId);

    @Modifying(flushAutomatically = true, clearAutomatically = false)
    @Transactional
    @Query("DELETE FROM RecallNotice n WHERE n.batch.id = :batchId")
    int hardDeleteByBatchId(@Param("batchId") Long batchId);

    List<RecallNotice> findAllByOrderByCreatedAtDesc();

    List<RecallNotice> findByActiveTrueOrderByCreatedAtDesc();

    List<RecallNotice> findByBatchAndActiveTrueOrderByCreatedAtDesc(Batch batch);

    Optional<RecallNotice> findFirstByBatchAndActiveTrueOrderByCreatedAtDesc(Batch batch);

    long countByActiveTrue();

    // Avoid LazyInitializationException when rendering admin templates
    @Query("""
            SELECT n
            FROM RecallNotice n
            JOIN FETCH n.batch b
            LEFT JOIN FETCH n.createdBy cb
            ORDER BY n.createdAt DESC
            """)
    List<RecallNotice> findAllWithBatchOrderByCreatedAtDesc();

    @Query("""
            SELECT n
            FROM RecallNotice n
            JOIN FETCH n.batch b
            LEFT JOIN FETCH n.createdBy cb
            WHERE n.active = true
            ORDER BY n.createdAt DESC
            """)
    List<RecallNotice> findActiveWithBatchOrderByCreatedAtDesc();

    @Query("""
            SELECT n
            FROM RecallNotice n
            JOIN FETCH n.batch b
            WHERE b = :batch AND n.active = true
            ORDER BY n.createdAt DESC
            """)
    List<RecallNotice> findActiveForBatchWithBatch(@Param("batch") Batch batch);

    @Query("""
            SELECT n
            FROM RecallNotice n
            JOIN FETCH n.batch b
            WHERE b = :batch AND n.active = true
            ORDER BY n.createdAt DESC
            """)
    Optional<RecallNotice> findFirstActiveForBatchWithBatch(@Param("batch") Batch batch);

    @Query("""
            SELECT n
            FROM RecallNotice n
            JOIN FETCH n.batch b
            LEFT JOIN FETCH b.submission s
            LEFT JOIN FETCH s.farmer f
            LEFT JOIN FETCH n.createdBy cb
            WHERE n.id = :id
            """)
    Optional<RecallNotice> findByIdWithBatchSubmissionFarmer(@Param("id") Long id);
}
