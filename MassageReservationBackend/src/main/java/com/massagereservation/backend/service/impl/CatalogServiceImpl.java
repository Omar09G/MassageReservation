package com.massagereservation.backend.service.impl;

import java.util.List;
import java.util.Objects;

import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.http.HttpStatus;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.massagereservation.backend.dto.request.CatalogUpsertRequest;
import com.massagereservation.backend.dto.response.CatalogItemResponse;
import com.massagereservation.backend.entity.BaseCodeCatalogEntity;
import com.massagereservation.backend.entity.DayOfWeekCatalog;
import com.massagereservation.backend.entity.MassageCategoryCatalog;
import com.massagereservation.backend.entity.NotificationChannelCatalog;
import com.massagereservation.backend.entity.NotificationStatusCatalog;
import com.massagereservation.backend.entity.ReservationStatusCatalog;
import com.massagereservation.backend.entity.ServiceLocationTypeCatalog;
import com.massagereservation.backend.entity.SystemSetting;
import com.massagereservation.backend.entity.UserStatusCatalog;
import com.massagereservation.backend.entity.UserTypeCatalog;
import com.massagereservation.backend.enums.CatalogType;
import com.massagereservation.backend.exception.BusinessException;
import com.massagereservation.backend.exception.ResourceNotFoundException;
import com.massagereservation.backend.repository.DayOfWeekCatalogRepository;
import com.massagereservation.backend.repository.MassageCategoryCatalogRepository;
import com.massagereservation.backend.repository.NotificationChannelCatalogRepository;
import com.massagereservation.backend.repository.NotificationStatusCatalogRepository;
import com.massagereservation.backend.repository.ReservationStatusCatalogRepository;
import com.massagereservation.backend.repository.ServiceLocationTypeCatalogRepository;
import com.massagereservation.backend.repository.SystemSettingRepository;
import com.massagereservation.backend.repository.UserStatusCatalogRepository;
import com.massagereservation.backend.repository.UserTypeCatalogRepository;
import com.massagereservation.backend.service.RateLimitService;
import com.massagereservation.backend.service.catalog.CatalogService;
import com.massagereservation.backend.util.FunctionUtilsGeneric;
import com.massagereservation.backend.util.GenericMessageCodeError;

import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class CatalogServiceImpl implements CatalogService {

  private final UserTypeCatalogRepository userTypeCatalogRepository;
  private final UserStatusCatalogRepository userStatusCatalogRepository;
  private final DayOfWeekCatalogRepository dayOfWeekCatalogRepository;
  private final ServiceLocationTypeCatalogRepository serviceLocationTypeCatalogRepository;
  private final ReservationStatusCatalogRepository reservationStatusCatalogRepository;
  private final NotificationChannelCatalogRepository notificationChannelCatalogRepository;
  private final NotificationStatusCatalogRepository notificationStatusCatalogRepository;
  private final MassageCategoryCatalogRepository massageCategoryCatalogRepository;
  private final SystemSettingRepository systemSettingRepository;
  private final RateLimitService rateLimitService;

  @Override
  @Cacheable(value = "catalogs", key = "#a0?.name()") 
  @Transactional(readOnly = true)
  public List<CatalogItemResponse> listCatalog(CatalogType type, HttpServletRequest httpRequest) {

    rateLimitService.checkCatalogListLimit(
        ("CATALOG_" + type.name()).toLowerCase(), FunctionUtilsGeneric.getClientIp(httpRequest));

    return switch (type) {
      case USER_TYPE ->
          userTypeCatalogRepository.findAll().stream().map(this::mapUserType).toList();
      case USER_STATUS ->
          userStatusCatalogRepository.findAll().stream().map(this::mapUserStatus).toList();
      case DAY_OF_WEEK -> dayOfWeekCatalogRepository.findAll().stream().map(this::mapDay).toList();
      case SERVICE_LOCATION_TYPE ->
          serviceLocationTypeCatalogRepository.findAll().stream()
              .map(this::mapServiceLocation)
              .toList();
      case RESERVATION_STATUS ->
          reservationStatusCatalogRepository.findAll().stream()
              .map(this::mapReservationStatus)
              .toList();
      case NOTIFICATION_CHANNEL ->
          notificationChannelCatalogRepository.findAll().stream()
              .map(this::mapNotificationChannel)
              .toList();
      case NOTIFICATION_STATUS ->
          notificationStatusCatalogRepository.findAll().stream()
              .map(this::mapNotificationStatus)
              .toList();
      case MASSAGE_CATEGORY ->
          massageCategoryCatalogRepository.findAll().stream()
              .map(this::mapMassageCategory)
              .toList();
      case SYSTEM_SETTING ->
          systemSettingRepository.findAll().stream().map(this::mapSystemSetting).toList();
    };
  }

  @Override
  @CacheEvict(value = "catalogs", key = "#a0?.name()")
  @Transactional
  public CatalogItemResponse create(
      CatalogType type, CatalogUpsertRequest request, String traceId) {
    return switch (type) {
      case USER_TYPE ->
          mapUserType(userTypeCatalogRepository.save(applyBase(new UserTypeCatalog(), request)));
      case USER_STATUS ->
          mapUserStatus(
              userStatusCatalogRepository.save(applyBase(new UserStatusCatalog(), request)));
      case DAY_OF_WEEK -> {
        DayOfWeekCatalog entity = new DayOfWeekCatalog();
        entity.setCode(required(request.code(), "code"));
        entity.setName(required(request.name(), "name"));
        entity.setIsoDayNumber(request.isoDayNumber());
        yield mapDay(dayOfWeekCatalogRepository.save(entity));
      }
      case SERVICE_LOCATION_TYPE ->
          mapServiceLocation(
              serviceLocationTypeCatalogRepository.save(
                  applyBase(new ServiceLocationTypeCatalog(), request)));
      case RESERVATION_STATUS -> {
        ReservationStatusCatalog entity = applyBase(new ReservationStatusCatalog(), request);
        entity.setTerminal(Boolean.TRUE.equals(request.active()));
        yield mapReservationStatus(reservationStatusCatalogRepository.save(entity));
      }
      case NOTIFICATION_CHANNEL ->
          mapNotificationChannel(
              notificationChannelCatalogRepository.save(
                  applyBase(new NotificationChannelCatalog(), request)));
      case NOTIFICATION_STATUS ->
          mapNotificationStatus(
              notificationStatusCatalogRepository.save(
                  applyBase(new NotificationStatusCatalog(), request)));
      case MASSAGE_CATEGORY ->
          mapMassageCategory(
              massageCategoryCatalogRepository.save(
                  applyBase(new MassageCategoryCatalog(), request)));
      case SYSTEM_SETTING -> {
        SystemSetting entity = new SystemSetting();
        entity.setSettingKey(required(request.settingKey(), "settingKey"));
        entity.setSettingValue(required(request.settingValue(), "settingValue"));
        entity.setDescription(request.description());
        yield mapSystemSetting(systemSettingRepository.save(entity));
      }
    };
  }

  @Override
  @CacheEvict(value = "catalogs", key = "#a0?.name()")
  @Transactional
  public CatalogItemResponse update(
      CatalogType type, Long itemId, CatalogUpsertRequest request, String traceId) {
    return switch (type) {
      case USER_TYPE ->
          mapUserType(
              userTypeCatalogRepository.save(
                  applyBase(
                      Objects.requireNonNull(
                          fetch(userTypeCatalogRepository, Objects.requireNonNull(itemId))),
                      request)));
      case USER_STATUS ->
          mapUserStatus(
              userStatusCatalogRepository.save(
                  applyBase(
                      Objects.requireNonNull(
                          fetch(userStatusCatalogRepository, Objects.requireNonNull(itemId))),
                      request)));
      case DAY_OF_WEEK -> {
        DayOfWeekCatalog entity = fetch(dayOfWeekCatalogRepository, Objects.requireNonNull(itemId));
        entity.setCode(required(request.code(), "code"));
        entity.setName(required(request.name(), "name"));
        entity.setIsoDayNumber(request.isoDayNumber());
        yield mapDay(dayOfWeekCatalogRepository.save(entity));
      }
      case SERVICE_LOCATION_TYPE ->
          mapServiceLocation(
              serviceLocationTypeCatalogRepository.save(
                  applyBase(
                      Objects.requireNonNull(
                          fetch(
                              serviceLocationTypeCatalogRepository,
                              Objects.requireNonNull(itemId))),
                      request)));
      case RESERVATION_STATUS -> {
        ReservationStatusCatalog entity =
            applyBase(
                Objects.requireNonNull(
                    fetch(reservationStatusCatalogRepository, Objects.requireNonNull(itemId))),
                request);

        if (request.active() != null) {
          entity.setTerminal(request.active());
        }
        yield mapReservationStatus(
            reservationStatusCatalogRepository.save(Objects.requireNonNull(entity)));
      }
      case NOTIFICATION_CHANNEL ->
          mapNotificationChannel(
              notificationChannelCatalogRepository.save(
                  applyBase(
                      Objects.requireNonNull(
                          fetch(
                              notificationChannelCatalogRepository,
                              Objects.requireNonNull(itemId))),
                      request)));
      case NOTIFICATION_STATUS ->
          mapNotificationStatus(
              notificationStatusCatalogRepository.save(
                  applyBase(
                      Objects.requireNonNull(
                          fetch(
                              notificationStatusCatalogRepository, Objects.requireNonNull(itemId))),
                      request)));
      case MASSAGE_CATEGORY ->
          mapMassageCategory(
              massageCategoryCatalogRepository.save(
                  applyBase(
                      Objects.requireNonNull(
                          fetch(massageCategoryCatalogRepository, Objects.requireNonNull(itemId))),
                      request)));
      case SYSTEM_SETTING -> {
        SystemSetting entity =
            Objects.requireNonNull(fetch(systemSettingRepository, Objects.requireNonNull(itemId)));
        entity.setSettingKey(required(request.settingKey(), "settingKey"));
        entity.setSettingValue(required(request.settingValue(), "settingValue"));
        entity.setDescription(request.description());
        yield mapSystemSetting(systemSettingRepository.save(entity));
      }
    };
  }

  @Override
  @CacheEvict(value = "catalogs", key = "#a0?.name()")
  @Transactional
  public void delete(CatalogType type, Long itemId, String traceId) {
    switch (type) {
      case USER_TYPE ->
          userTypeCatalogRepository.delete(
              Objects.requireNonNull(
                  fetch(userTypeCatalogRepository, Objects.requireNonNull(itemId))));
      case USER_STATUS ->
          userStatusCatalogRepository.delete(
              Objects.requireNonNull(
                  fetch(userStatusCatalogRepository, Objects.requireNonNull(itemId))));
      case DAY_OF_WEEK ->
          dayOfWeekCatalogRepository.delete(
              Objects.requireNonNull(
                  fetch(dayOfWeekCatalogRepository, Objects.requireNonNull(itemId))));
      case SERVICE_LOCATION_TYPE ->
          serviceLocationTypeCatalogRepository.delete(
              Objects.requireNonNull(
                  fetch(serviceLocationTypeCatalogRepository, Objects.requireNonNull(itemId))));
      case RESERVATION_STATUS ->
          reservationStatusCatalogRepository.delete(
              Objects.requireNonNull(
                  fetch(reservationStatusCatalogRepository, Objects.requireNonNull(itemId))));
      case NOTIFICATION_CHANNEL ->
          notificationChannelCatalogRepository.delete(
              Objects.requireNonNull(
                  fetch(notificationChannelCatalogRepository, Objects.requireNonNull(itemId))));
      case NOTIFICATION_STATUS ->
          notificationStatusCatalogRepository.delete(
              Objects.requireNonNull(
                  fetch(notificationStatusCatalogRepository, Objects.requireNonNull(itemId))));
      case MASSAGE_CATEGORY ->
          massageCategoryCatalogRepository.delete(
              Objects.requireNonNull(
                  fetch(massageCategoryCatalogRepository, Objects.requireNonNull(itemId))));
      case SYSTEM_SETTING ->
          systemSettingRepository.delete(
              Objects.requireNonNull(
                  fetch(systemSettingRepository, Objects.requireNonNull(itemId))));
    }
  }

  private <T> T fetch(
      org.springframework.data.jpa.repository.JpaRepository<T, Long> repository, @NonNull Long id) {
    return repository
        .findById(id)
        .orElseThrow(
            () -> new ResourceNotFoundException(GenericMessageCodeError.CATALOG_NOT_FOUND));
  }

  private <T extends BaseCodeCatalogEntity> T applyBase(T entity, CatalogUpsertRequest request) {
    entity.setCode(required(request.code(), "code"));
    entity.setName(required(request.name(), "name"));
    entity.setDescription(request.description());
    if (entity instanceof UserTypeCatalog userTypeCatalog && request.active() != null) {
      userTypeCatalog.setActive(request.active());
    }
    if (entity instanceof UserStatusCatalog userStatusCatalog && request.active() != null) {
      userStatusCatalog.setActive(request.active());
    }
    if (entity instanceof MassageCategoryCatalog massageCategoryCatalog
        && request.active() != null) {
      massageCategoryCatalog.setActive(request.active());
    }
    return entity;
  }

  private String required(String value, String field) {
    if (value == null || value.isBlank()) {
      throw new BusinessException(
          GenericMessageCodeError.CATALOG_FIELD_REQUIRED,
          GenericMessageCodeError.FIELD_IS_REQUIRED + ": " + field,
          HttpStatus.BAD_REQUEST);
    }
    return value;
  }

  private CatalogItemResponse mapUserType(UserTypeCatalog entity) {
    return CatalogItemResponse.builder()
        .id(entity.getUserTypeId())
        .code(entity.getCode())
        .name(entity.getName())
        .description(entity.getDescription())
        .active(entity.getActive())
        .build();
  }

  private CatalogItemResponse mapUserStatus(UserStatusCatalog entity) {
    return CatalogItemResponse.builder()
        .id(entity.getUserStatusId())
        .code(entity.getCode())
        .name(entity.getName())
        .description(entity.getDescription())
        .active(entity.getActive())
        .build();
  }

  private CatalogItemResponse mapDay(DayOfWeekCatalog entity) {
    return CatalogItemResponse.builder()
        .id(entity.getDayOfWeekId())
        .code(entity.getCode())
        .name(entity.getName())
        .isoDayNumber(entity.getIsoDayNumber())
        .build();
  }

  private CatalogItemResponse mapServiceLocation(ServiceLocationTypeCatalog entity) {
    return CatalogItemResponse.builder()
        .id(entity.getServiceLocationTypeId())
        .code(entity.getCode())
        .name(entity.getName())
        .description(entity.getDescription())
        .build();
  }

  private CatalogItemResponse mapReservationStatus(ReservationStatusCatalog entity) {
    return CatalogItemResponse.builder()
        .id(entity.getReservationStatusId())
        .code(entity.getCode())
        .name(entity.getName())
        .description(entity.getDescription())
        .active(entity.getTerminal())
        .build();
  }

  private CatalogItemResponse mapNotificationChannel(NotificationChannelCatalog entity) {
    return CatalogItemResponse.builder()
        .id(entity.getNotificationChannelId())
        .code(entity.getCode())
        .name(entity.getName())
        .description(entity.getDescription())
        .build();
  }

  private CatalogItemResponse mapNotificationStatus(NotificationStatusCatalog entity) {
    return CatalogItemResponse.builder()
        .id(entity.getNotificationStatusId())
        .code(entity.getCode())
        .name(entity.getName())
        .description(entity.getDescription())
        .build();
  }

  private CatalogItemResponse mapMassageCategory(MassageCategoryCatalog entity) {
    return CatalogItemResponse.builder()
        .id(entity.getMassageCategoryId())
        .code(entity.getCode())
        .name(entity.getName())
        .description(entity.getDescription())
        .active(entity.getActive())
        .build();
  }

  private CatalogItemResponse mapSystemSetting(SystemSetting entity) {
    return CatalogItemResponse.builder()
        .id(entity.getSettingId())
        .settingKey(entity.getSettingKey())
        .settingValue(entity.getSettingValue())
        .description(entity.getDescription())
        .build();
  }
}
