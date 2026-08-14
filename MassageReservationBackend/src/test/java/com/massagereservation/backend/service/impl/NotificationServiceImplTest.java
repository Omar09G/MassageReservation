package com.massagereservation.backend.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.massagereservation.backend.dto.notification.NotificationCommand;
import com.massagereservation.backend.dto.response.NotificationResponse;
import com.massagereservation.backend.entity.AppUser;
import com.massagereservation.backend.entity.Notification;
import com.massagereservation.backend.entity.NotificationChannelCatalog;
import com.massagereservation.backend.entity.NotificationStatusCatalog;
import com.massagereservation.backend.entity.Reservation;
import com.massagereservation.backend.event.NotificationCreatedEvent;
import com.massagereservation.backend.exception.ResourceNotFoundException;
import com.massagereservation.backend.mapper.NotificationMapper;
import com.massagereservation.backend.repository.AppUserRepository;
import com.massagereservation.backend.repository.NotificationChannelCatalogRepository;
import com.massagereservation.backend.repository.NotificationRepository;
import com.massagereservation.backend.repository.NotificationStatusCatalogRepository;
import com.massagereservation.backend.repository.ReservationRepository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

@ExtendWith(MockitoExtension.class)
class NotificationServiceImplTest {

  @Mock private NotificationRepository notificationRepository;
  @Mock private NotificationChannelCatalogRepository channelRepository;
  @Mock private NotificationStatusCatalogRepository statusRepository;
  @Mock private AppUserRepository appUserRepository;
  @Mock private ReservationRepository reservationRepository;
  @Mock private NotificationMapper notificationMapper;
  @Mock private ApplicationEventPublisher eventPublisher;

  @InjectMocks private NotificationServiceImpl service;

  @Test
  void create_validCommand_persistsAndPublishesEvent() {
    NotificationChannelCatalog channel = channel("EMAIL");
    NotificationStatusCatalog pending = status("PENDING");
    AppUser recipient = user(10L);
    Notification saved = notificationWith(recipient);

    when(channelRepository.findByCode("EMAIL")).thenReturn(Optional.of(channel));
    when(statusRepository.findByCode("PENDING")).thenReturn(Optional.of(pending));
    when(appUserRepository.findById(10L)).thenReturn(Optional.of(recipient));
    when(notificationRepository.save(any(Notification.class))).thenReturn(saved);
    when(notificationMapper.toResponse(any(Notification.class)))
        .thenReturn(NotificationResponse.builder().notificationId(5L).build());

    NotificationCommand command =
        new NotificationCommand(
            null, 10L, null, null, null, "EMAIL", "RESERVATION.CREATED", "title", "message", "{}");

    NotificationResponse result = service.create(command, "trace-1");

    assertThat(result.notificationId()).isEqualTo(5L);
    ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
    verify(notificationRepository).save(captor.capture());
    assertThat(captor.getValue().getChannel().getCode()).isEqualTo("EMAIL");
    assertThat(captor.getValue().getStatus().getCode()).isEqualTo("PENDING");
    assertThat(captor.getValue().getRecipientUser().getUserId()).isEqualTo(10L);
    assertThat(captor.getValue().getType()).isEqualTo("RESERVATION.CREATED");

    verify(eventPublisher).publishEvent(any(NotificationCreatedEvent.class));
  }

  @Test
  void create_withOptionalRefs_resolvesAllUsersAndReservation() {
    NotificationChannelCatalog channel = channel("EMAIL");
    NotificationStatusCatalog pending = status("PENDING");
    AppUser recipient = user(10L);
    AppUser sender = user(11L);
    AppUser therapist = user(12L);
    AppUser customer = user(13L);
    Reservation reservation = new Reservation();
    reservation.setReservationId(7L);
    Notification saved = notificationWith(recipient);
    saved.setSenderUser(sender);
    saved.setTherapistUser(therapist);
    saved.setCustomerUser(customer);
    saved.setReservation(reservation);

    when(channelRepository.findByCode("EMAIL")).thenReturn(Optional.of(channel));
    when(statusRepository.findByCode("PENDING")).thenReturn(Optional.of(pending));
    when(appUserRepository.findById(10L)).thenReturn(Optional.of(recipient));
    when(appUserRepository.findById(11L)).thenReturn(Optional.of(sender));
    when(appUserRepository.findById(12L)).thenReturn(Optional.of(therapist));
    when(appUserRepository.findById(13L)).thenReturn(Optional.of(customer));
    when(reservationRepository.findById(7L)).thenReturn(Optional.of(reservation));
    when(notificationRepository.save(any(Notification.class))).thenReturn(saved);
    when(notificationMapper.toResponse(any(Notification.class)))
        .thenReturn(NotificationResponse.builder().notificationId(5L).build());

    NotificationCommand command =
        new NotificationCommand(11L, 10L, 13L, 12L, 7L, "EMAIL", "TYPE", "title", "message", "{}");

    service.create(command, "trace-1");

    ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
    verify(notificationRepository).save(captor.capture());
    Notification savedNotif = captor.getValue();
    assertThat(savedNotif.getSenderUser().getUserId()).isEqualTo(11L);
    assertThat(savedNotif.getTherapistUser().getUserId()).isEqualTo(12L);
    assertThat(savedNotif.getCustomerUser().getUserId()).isEqualTo(13L);
    assertThat(savedNotif.getReservation().getReservationId()).isEqualTo(7L);
  }

  @Test
  void create_senderNotFound_throwsNotFound() {
    when(channelRepository.findByCode("EMAIL")).thenReturn(Optional.of(channel("EMAIL")));
    when(statusRepository.findByCode("PENDING")).thenReturn(Optional.of(status("PENDING")));
    when(appUserRepository.findById(10L)).thenReturn(Optional.of(user(10L)));
    when(appUserRepository.findById(11L)).thenReturn(Optional.empty());

    NotificationCommand command =
        new NotificationCommand(
            11L, 10L, null, null, null, "EMAIL", "TYPE", "title", "message", "{}");

    assertThatThrownBy(() -> service.create(command, "trace"))
        .isInstanceOf(ResourceNotFoundException.class);
    verify(notificationRepository, never()).save(any());
  }

  @Test
  void create_channelNotFound_throwsNotFound() {
    when(channelRepository.findByCode("EMAIL")).thenReturn(Optional.empty());

    NotificationCommand command =
        new NotificationCommand(null, 10L, null, null, null, "EMAIL", "TYPE", "t", "m", null);

    assertThatThrownBy(() -> service.create(command, "trace"))
        .isInstanceOf(ResourceNotFoundException.class);
    verify(notificationRepository, never()).save(any());
  }

  @Test
  void create_recipientNotFound_throwsNotFound() {
    when(channelRepository.findByCode("EMAIL")).thenReturn(Optional.of(channel("EMAIL")));
    when(statusRepository.findByCode("PENDING")).thenReturn(Optional.of(status("PENDING")));
    when(appUserRepository.findById(10L)).thenReturn(Optional.empty());

    NotificationCommand command =
        new NotificationCommand(null, 10L, null, null, null, "EMAIL", "TYPE", "t", "m", null);

    assertThatThrownBy(() -> service.create(command, "trace"))
        .isInstanceOf(ResourceNotFoundException.class);
  }

  @Test
  void listForRecipient_returnsMappedNotifications() {
    Notification notification = notificationWith(user(10L));
    when(notificationRepository.findByRecipientUserUserIdOrderByCreatedAtLocalDesc(10L))
        .thenReturn(List.of(notification));
    when(notificationMapper.toResponse(any(Notification.class)))
        .thenReturn(NotificationResponse.builder().notificationId(5L).recipientUserId(10L).build());

    List<NotificationResponse> result = service.listForRecipient(10L);

    assertThat(result).hasSize(1);
    assertThat(result.get(0).notificationId()).isEqualTo(5L);
  }

  @Test
  void markAsRead_pending_setsReadStatus() {
    Notification notification = notificationWith(user(10L));
    notification.setStatus(status("PENDING"));
    when(notificationRepository.findByIdAndRecipientUserId(5L, 10L))
        .thenReturn(Optional.of(notification));
    when(statusRepository.findByCode("READ")).thenReturn(Optional.of(status("READ")));
    when(notificationMapper.toResponse(any(Notification.class)))
        .thenReturn(NotificationResponse.builder().notificationId(5L).build());

    service.markAsRead(5L, 10L, "trace");

    assertThat(notification.getStatus().getCode()).isEqualTo("READ");
    assertThat(notification.getReadAtLocal()).isNotNull();
  }

  @Test
  void markAsRead_alreadyRead_doesNotChange() {
    Notification notification = notificationWith(user(10L));
    notification.setStatus(status("READ"));
    when(notificationRepository.findByIdAndRecipientUserId(5L, 10L))
        .thenReturn(Optional.of(notification));
    when(notificationMapper.toResponse(any(Notification.class)))
        .thenReturn(NotificationResponse.builder().notificationId(5L).build());

    service.markAsRead(5L, 10L, "trace");

    verify(statusRepository, never()).findByCode("READ");
    assertThat(notification.getReadAtLocal()).isNull();
  }

  @Test
  void markAsRead_notFound_throwsNotFound() {
    when(notificationRepository.findByIdAndRecipientUserId(99L, 10L)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> service.markAsRead(99L, 10L, "trace"))
        .isInstanceOf(ResourceNotFoundException.class);
  }

  @Test
  void markSent_delegatesToRepository() {
    NotificationStatusCatalog sent = status("SENT");
    when(statusRepository.findByCode("SENT")).thenReturn(Optional.of(sent));

    service.markSent(5L);

    ArgumentCaptor<LocalDateTime> captor = ArgumentCaptor.forClass(LocalDateTime.class);
    verify(notificationRepository).markSent(eq(5L), eq(sent), captor.capture());
    assertThat(captor.getValue()).isNotNull();
  }

  @Test
  void markSent_statusNotFound_throwsNotFound() {
    when(statusRepository.findByCode("SENT")).thenReturn(Optional.empty());

    assertThatThrownBy(() -> service.markSent(5L)).isInstanceOf(ResourceNotFoundException.class);
  }

  private Notification notificationWith(AppUser recipient) {
    Notification notification = new Notification();
    notification.setNotificationId(5L);
    notification.setRecipientUser(recipient);
    notification.setChannel(channel("EMAIL"));
    notification.setStatus(status("PENDING"));
    notification.setType("TYPE");
    notification.setTitle("title");
    notification.setMessage("message");
    notification.setPayloadJson("{}");
    notification.setCreatedAtLocal(LocalDateTime.of(2026, 8, 11, 10, 0));
    return notification;
  }

  private NotificationChannelCatalog channel(String code) {
    NotificationChannelCatalog channel = new NotificationChannelCatalog();
    channel.setCode(code);
    return channel;
  }

  private NotificationStatusCatalog status(String code) {
    NotificationStatusCatalog status = new NotificationStatusCatalog();
    status.setCode(code);
    return status;
  }

  private AppUser user(Long id) {
    AppUser user = new AppUser();
    user.setUserId(id);
    return user;
  }
}
