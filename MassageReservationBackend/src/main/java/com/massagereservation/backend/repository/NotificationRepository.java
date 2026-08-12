package com.massagereservation.backend.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.massagereservation.backend.entity.Notification;
import com.massagereservation.backend.entity.NotificationStatusCatalog;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

  List<Notification> findByRecipientUserUserIdOrderByCreatedAtLocalDesc(Long recipientUserId);

  @Query(
      "select n from Notification n join n.status s "
          + "where s.code = :statusCode order by n.createdAtLocal asc")
  List<Notification> findPendingByStatusCode(@Param("statusCode") String statusCode);

  @Query(
      "select n from Notification n where n.notificationId = :id and n.recipientUser.userId = :userId")
  Optional<Notification> findByIdAndRecipientUserId(
      @Param("id") Long notificationId, @Param("userId") Long recipientUserId);

  @Query(
      "select n from Notification n join n.status s "
          + "where s.code = :statusCode and n.createdAtLocal <= :createdBefore "
          + "order by n.createdAtLocal asc")
  List<Notification> findAllForRelay(
      @Param("statusCode") String statusCode, @Param("createdBefore") LocalDateTime createdBefore);

  @Modifying
  @Query(
      "update Notification n set n.status = :status, n.sentAtLocal = :sentAt "
          + "where n.notificationId = :id and n.status.code = 'PENDING'")
  int markSent(
      @Param("id") Long notificationId,
      @Param("status") NotificationStatusCatalog status,
      @Param("sentAt") LocalDateTime sentAt);
}
