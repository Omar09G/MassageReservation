package com.massagereservation.backend.messaging;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.massagereservation.backend.entity.AppUser;
import com.massagereservation.backend.entity.Notification;
import com.massagereservation.backend.entity.NotificationChannelCatalog;
import com.massagereservation.backend.entity.NotificationStatusCatalog;
import com.massagereservation.backend.entity.Reservation;
import com.massagereservation.backend.repository.NotificationRepository;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class NotificationRelaySchedulerTest {

  @Mock private NotificationRepository notificationRepository;
  @Mock private NotificationPublisher publisher;
  @Mock private AppUser recipientUser;
  @Mock private AppUser customerUser;
  @Mock private AppUser therapistUser;
  @Mock private Reservation reservation;
  @Mock private NotificationChannelCatalog channel;
  @Mock private NotificationStatusCatalog status;

  @InjectMocks private NotificationRelayScheduler scheduler;

  @Test
  void publishesEachPendingNotification() {
    Notification n = buildNotification(42L);
    when(notificationRepository.findAllForRelay(any(), any())).thenReturn(List.of(n));
    when(recipientUser.getUserId()).thenReturn(10L);
    when(customerUser.getUserId()).thenReturn(11L);
    when(therapistUser.getUserId()).thenReturn(12L);
    when(reservation.getReservationId()).thenReturn(7L);
    when(channel.getCode()).thenReturn("IN_APP");

    scheduler.relayPendingNotifications();

    verify(publisher, times(1)).publish(any(), eq(true));
  }

  @Test
  void doesNothingWhenNoPendingNotifications() {
    when(notificationRepository.findAllForRelay(any(), any())).thenReturn(List.of());

    scheduler.relayPendingNotifications();

    verify(publisher, never()).publish(any(), anyBoolean());
  }

  private Notification buildNotification(Long id) {
    Notification n = new Notification();
    n.setNotificationId(id);
    n.setRecipientUser(recipientUser);
    n.setCustomerUser(customerUser);
    n.setTherapistUser(therapistUser);
    n.setReservation(reservation);
    n.setChannel(channel);
    n.setStatus(status);
    n.setType("IN_APP");
    n.setTitle("title");
    n.setMessage("message");
    n.setPayloadJson("{}");
    n.setCreatedAtLocal(LocalDateTime.of(2026, 8, 11, 18, 22, 24));
    return n;
  }
}
