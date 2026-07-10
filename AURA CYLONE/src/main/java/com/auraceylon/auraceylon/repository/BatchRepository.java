package com.auraceylon.auraceylon.repository;

import com.auraceylon.auraceylon.entity.Batch;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface BatchRepository extends JpaRepository<Batch, Long> {

    List<Batch> findAllByOrderByCreatedAtDesc();

    Optional<Batch> findByBatchCode(String batchCode);
    boolean existsByBatchCode(String batchCode);

    // Used when we must access submission + farmer outside OpenSessionInView
    @Query("""
            SELECT DISTINCT b
            FROM Batch b
            LEFT JOIN FETCH b.submission s
            LEFT JOIN FETCH s.farmer f
            WHERE b.id = :id
            """)
    Optional<Batch> findByIdWithSubmissionFarmer(@Param("id") Long id);

    @Query("""
            SELECT DISTINCT b
            FROM Batch b
            LEFT JOIN FETCH b.submission s
            LEFT JOIN FETCH s.farmer f
            WHERE b.batchCode = :code
            """)
    Optional<Batch> findByBatchCodeWithSubmissionFarmer(@Param("code") String code);

    List<Batch> findByIsPublishedTrueOrderByCreatedAtDesc();

    long count();

    List<Batch> findBySubmission_Id(Long submissionId);

    // ── Used by product detail page to get buyable batches for a spice ──
    List<Batch> findBySubmission_SpiceNameAndIsPublishedTrue(String spiceName);

    // ── Used by admin & farmer dashboards to show the QR for each approved submission ──
    Optional<Batch> findFirstBySubmission_IdOrderByCreatedAtDesc(Long submissionId);
}