package com.company.hcm.notifications.repository;

import com.company.hcm.notifications.entity.Notification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface NotificationRepository extends JpaRepository<Notification, String> {

    @Query("SELECT n FROM Notification n WHERE n.userId IS NULL OR n.userId = :userId ORDER BY n.createdAt DESC")
    List<Notification> findVisibleToUser(@Param("userId") String userId);

    @Modifying
    @Query("UPDATE Notification n SET n.isRead = true WHERE (n.userId IS NULL OR n.userId = :userId) AND n.isRead = false")
    int markAllVisibleRead(@Param("userId") String userId);
}
