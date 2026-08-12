package com.massagereservation.backend.service.impl;

import com.massagereservation.backend.dto.notification.NotificationCommand;
import com.massagereservation.backend.dto.notification.NotificationMessage;
import com.massagereservation.backend.dto.response.NotificationResponse;
import com.massagereservation.backend.entity.AppUser;
import com.massagereservation.backend.entity.Notification;
import com.massagereservation.backend.entity.NotificationChannelCatalog;
import com.massagereservation.backend.entity.NotificationStatusCatalog;
import com.massagereservation.backend.event.NotificationCreatedEvent;
import com.massagereservation.backend.exception.ResourceNotFoundException;
import com.massagereservation.backend.mapper.NotificationMapper;
import com.massagereservation.backend.repository.AppUserRepository;
import com.massagereservation.backend.repository.NotificationChannelCatalogRepository;
import com.massagereservation.backend.repository.NotificationRepository;
import com.massagereservation.backend.repository.NotificationStatusCatalogRepository;
import com.massagereservation.backend.repository.ReservationRepository;
import com.massagereservation.backend.service.NotificationService;
import com.massagereservation.backend.util.GenericMessageCode;
import com.massagereservation.backend.util.GenericMessageCodeError;
import com.massagereservation.backend.util.GenericMessageMQ;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationServiceImpl implements NotificationService {

  private final NotificationRepository notificationRepository;
  private final NotificationChannelCatalogRepository channelRepository;
  private final NotificationStatusCatalogRepository statusRepository;
  private final AppUserRepository appUserRepository;
  private final ReservationRepository reservationRepository;
  private final NotificationMapper notificationMapper;
  private final ApplicationEventPublisher eventPublisher;

  @Override
  @Transactional
  public NotificationResponse create(NotificationCommand command, String traceId) {
    NotificationChannelCatalog channel =
        channelRepository
            .findByCode(command.channelCode())
            .orElseThrow(
                () ->
                    new ResourceNotFoundException(GenericMessageCodeError.NOTIFICATION_NOT_FOUND));
    NotificationStatusCatalog pending =
        statusRepository
            .findByCode(GenericMessageMQ.NOTIFICATION_STATUS_PENDING)
            .orElseThrow(
                () ->
                    new ResourceNotFoundException(GenericMessageCodeError.NOTIFICATION_NOT_FOUND));
    AppUser recipient =
        appUserRepository
            .findById(Objects.requireNonNull(command.recipientUserId()))
            .orElseThrow(
                () ->
                    new ResourceNotFoundException(GenericMessageCodeError.NOTIFICATION_NOT_FOUND));

    Notification notification = new Notification();
    notification.setChannel(channel);
    notification.setStatus(pending);
    notification.setRecipientUser(recipient);
    notification.setType(command.type());
    notification.setTitle(command.title());
    notification.setMessage(command.message());
    notification.setPayloadJson(command.payloadJson());

    if (command.senderUserId() != null) {
      notification.setSenderUser(
          appUserRepository
              .findById(command.senderUserId())
              .orElseThrow(
                  () ->
                      new ResourceNotFoundException(
                          GenericMessageCodeError.NOTIFICATION_NOT_FOUND)));
    }
    if (command.therapistUserId() != null) {
      notification.setTherapistUser(
          appUserRepository
              .findById(command.therapistUserId())
              .orElseThrow(
                  () ->
                      new ResourceNotFoundException(
                          GenericMessageCodeError.NOTIFICATION_NOT_FOUND)));
    }
    if (command.customerUserId() != null) {
      notification.setCustomerUser(
          appUserRepository
              .findById(command.customerUserId())
              .orElseThrow(
                  () ->
                      new ResourceNotFoundException(
                          GenericMessageCodeError.NOTIFICATION_NOT_FOUND)));
    }
    if (command.reservationId() != null) {
      notification.setReservation(
          reservationRepository
              .findById(command.reservationId())
              .orElseThrow(
                  () ->
                      new ResourceNotFoundException(
                          GenericMessageCodeError.NOTIFICATION_NOT_FOUND)));
    }

    Notification saved = notificationRepository.save(notification);
    eventPublisher.publishEvent(new NotificationCreatedEvent(toMessage(saved)));
    log.info(
        "Notification {} persisted as PENDING for recipient {} on channel {} (traceId={})",
        saved.getNotificationId(),
        command.recipientUserId(),
        command.channelCode(),
        traceId);
    return notificationMapper.toResponse(saved);
  }

  @Override
  @Transactional(readOnly = true)
  public List<NotificationResponse> listForRecipient(Long recipientUserId) {
    return notificationRepository
        .findByRecipientUserUserIdOrderByCreatedAtLocalDesc(recipientUserId)
        .stream()
        .map(notificationMapper::toResponse)
        .toList();
  }

  @Override
  @Transactional
  public NotificationResponse markAsRead(
      Long notificationId, Long recipientUserId, String traceId) {
    Notification notification =
        notificationRepository
            .findByIdAndRecipientUserId(notificationId, recipientUserId)
            .orElseThrow(
                () ->
                    new ResourceNotFoundException(GenericMessageCodeError.NOTIFICATION_NOT_FOUND));
    if (!GenericMessageMQ.NOTIFICATION_STATUS_READ.equals(notification.getStatus().getCode())) {
      NotificationStatusCatalog read =
          statusRepository
              .findByCode(GenericMessageMQ.NOTIFICATION_STATUS_READ)
              .orElseThrow(
                  () ->
                      new ResourceNotFoundException(
                          GenericMessageCodeError.NOTIFICATION_NOT_FOUND));
      notification.setStatus(read);
      notification.setReadAtLocal(LocalDateTime.now(ZoneId.of(GenericMessageCode.ZONE_ID_DEFAULT)));
    }
    return notificationMapper.toResponse(notification);
  }

  @Override
  @Transactional
  public void markSent(Long notificationId) {
    NotificationStatusCatalog sent =
        statusRepository
            .findByCode(GenericMessageMQ.NOTIFICATION_STATUS_SENT)
            .orElseThrow(
                () ->
                    new ResourceNotFoundException(GenericMessageCodeError.NOTIFICATION_NOT_FOUND));
    notificationRepository.markSent(
        notificationId, sent, LocalDateTime.now(ZoneId.of(GenericMessageCode.ZONE_ID_DEFAULT)));
  }

  private NotificationMessage toMessage(Notification notification) {
    return new NotificationMessage(
        notification.getNotificationId(),
        notification.getRecipientUser().getUserId(),
        notification.getCustomerUser() == null ? null : notification.getCustomerUser().getUserId(),
        notification.getTherapistUser() == null
            ? null
            : notification.getTherapistUser().getUserId(),
        notification.getReservation() == null
            ? null
            : notification.getReservation().getReservationId(),
        notification.getChannel().getCode(),
        notification.getType(),
        notification.getTitle(),
        notification.getMessage(),
        notification.getPayloadJson(),
        notification.getCreatedAtLocal());
  }
}
