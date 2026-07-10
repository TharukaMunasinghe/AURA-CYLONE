package com.auraceylon.auraceylon.repository;

import com.auraceylon.auraceylon.entity.Notification;
import com.auraceylon.auraceylon.entity.User;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

    long deleteByUser_Id(Long userId);

    /** All notifications for a user, newest first. Used by the /notifications page. */
    List<Notification> findByUserOrderByCreatedAtDesc(User user);

    /** Most recent N notifications — drives the header bell dropdown. */
    List<Notification> findByUserOrderByCreatedAtDesc(User user, Pageable pageable);

    /** Unread-only feed — used for the badge count on dashboards. */
    long countByUserAndReadFalse(User user);

    List<Notification> findByUserAndReadFalseOrderByCreatedAtDesc(User user);
}
