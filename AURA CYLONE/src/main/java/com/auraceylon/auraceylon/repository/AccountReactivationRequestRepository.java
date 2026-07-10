package com.auraceylon.auraceylon.repository;

import com.auraceylon.auraceylon.entity.AccountReactivationRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

@Repository
public interface AccountReactivationRequestRepository extends JpaRepository<AccountReactivationRequest, Long> {

    long deleteByUser_Id(Long userId);

    List<AccountReactivationRequest> findByStatusOrderByCreatedAtDesc(AccountReactivationRequest.Status status);
    List<AccountReactivationRequest> findAllByOrderByCreatedAtDesc();

    @Query("""
            SELECT r
            FROM AccountReactivationRequest r
            LEFT JOIN FETCH r.user u
            WHERE r.status = :status
            ORDER BY r.createdAt DESC
            """)
    List<AccountReactivationRequest> findByStatusWithUser(@Param("status") AccountReactivationRequest.Status status);

    @Query("""
            SELECT r
            FROM AccountReactivationRequest r
            LEFT JOIN FETCH r.user u
            WHERE r.id = :id
            """)
    Optional<AccountReactivationRequest> findByIdWithUser(@Param("id") Long id);
}

